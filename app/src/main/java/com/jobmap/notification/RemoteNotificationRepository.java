package com.jobmap.notification;

import androidx.annotation.MainThread;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Kho thông báo theo tài khoản, độc lập với NotificationRepository của chế độ demo. */
@MainThread
public final class RemoteNotificationRepository {

    public interface Observer {
        void onNotificationsChanged(List<JobNotification> notifications, int unreadCount);
        void onConnectionChanged(boolean connected);
        void onFailure(RemoteNotificationSource.Failure failure);
    }

    private final RemoteNotificationSource source;
    private final Observer observer;
    private final Map<String, JobNotification> notifications = new LinkedHashMap<>();
    private final Set<String> pendingRead = new HashSet<>();
    private RemoteNotificationSource.Subscription subscription;
    private String accountKey;
    private long generation;
    private boolean started;
    private boolean connected;

    public RemoteNotificationRepository(RemoteNotificationSource source, Observer observer) {
        this.source = Objects.requireNonNull(source);
        this.observer = Objects.requireNonNull(observer);
    }

    public static RemoteNotificationRepository forView(LifecycleOwner viewLifecycleOwner,
                                                       RemoteNotificationSource source,
                                                       Observer observer) {
        RemoteNotificationRepository repository = new RemoteNotificationRepository(source, observer);
        // Mỗi view dùng một kho. Việc dừng view không dừng kết nối Firebase của module khác.
        viewLifecycleOwner.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStart(LifecycleOwner owner) {
                repository.start();
            }

            @Override
            public void onStop(LifecycleOwner owner) {
                repository.stop();
            }

            @Override
            public void onDestroy(LifecycleOwner owner) {
                repository.stop();
                repository.setAccountKey(null);
                owner.getLifecycle().removeObserver(this);
            }
        });
        return repository;
    }

    public void start() {
        if (started) {
            return;
        }
        started = true;
        beginObservation();
    }

    public void stop() {
        if (started) {
            started = false;
            detach();
        }
    }

    public void setAccountKey(String key) {
        String next = hasText(key) ? key : null;
        if (Objects.equals(accountKey, next)) {
            return;
        }
        // Phải gỡ listener và bỏ dữ liệu cũ trước khi đăng ký theo tài khoản mới.
        detach();
        accountKey = next;
        if (started) {
            beginObservation();
        }
    }

    private void beginObservation() {
        long scope = generation;
        publish();
        if (!isCurrent(scope)) {
            return;
        }
        observer.onConnectionChanged(false);
        if (!isCurrent(scope) || accountKey == null) {
            return;
        }

        RemoteNotificationSource.Subscription attached = source.listen(accountKey, new RemoteNotificationSource.Observer() {
            @Override
            public void onSnapshot(List<JobNotification> items) {
                if (isCurrent(scope)) {
                    replaceSnapshot(items, scope);
                }
            }

            @Override
            public void onConnectionChanged(boolean connected) {
                if (isCurrent(scope)) {
                    RemoteNotificationRepository.this.connected = connected;
                    observer.onConnectionChanged(connected);
                }
            }

            @Override
            public void onFailure(RemoteNotificationSource.Failure failure) {
                if (!isCurrent(scope)) {
                    return;
                }
                if (failure == RemoteNotificationSource.Failure.PERMISSION_DENIED) {
                    notifications.clear();
                    pendingRead.clear();
                    publish();
                } else if (failure == RemoteNotificationSource.Failure.CONNECTION) {
                    onConnectionChanged(false);
                }
                if (isCurrent(scope)) {
                    observer.onFailure(failure);
                }
            }
        });
        if (isCurrent(scope)) {
            subscription = attached;
        } else {
            attached.cancel();
        }
    }

    private void detach() {
        // Tăng phiên trước khi hủy để cả callback đã xếp hàng cũng bị bỏ qua.
        generation++;
        connected = false;
        notifications.clear();
        pendingRead.clear();
        RemoteNotificationSource.Subscription previous = subscription;
        subscription = null;
        if (previous != null) {
            previous.cancel();
        }
    }

    private boolean isCurrent(long scope) {
        return started && generation == scope;
    }

    private void replaceSnapshot(List<JobNotification> items, long scope) {
        notifications.clear();
        boolean invalid = false;
        if (items != null) {
            for (JobNotification item : items) {
                if (item == null || !hasText(item.getNotificationId())
                        || (!hasText(item.getTitle()) && !hasText(item.getMessage()))) {
                    invalid = true;
                    continue;
                }
                // Cùng ID thì cập nhật nội dung và trạng thái, giữ thứ tự từ truy vấn.
                notifications.put(item.getNotificationId(), copy(item));
            }
        }
        publish();
        if (invalid && isCurrent(scope)) {
            observer.onFailure(RemoteNotificationSource.Failure.INVALID_DATA);
        }
    }

    public void markAsRead(String notificationId) {
        markUnreadItems(Collections.singletonList(notificationId));
    }

    public void markAllAsRead() {
        // Chỉ đánh dấu các thông báo đang có trong snapshot của tài khoản hiện tại.
        markUnreadItems(notifications.keySet());
    }

    private void markUnreadItems(Iterable<String> candidates) {
        if (!started || accountKey == null || subscription == null) {
            return;
        }
        List<String> ids = new ArrayList<>();
        for (String id : candidates) {
            JobNotification item = notifications.get(id);
            if (item != null && !item.isRead() && !pendingRead.contains(id)) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        // Không chủ động xếp thêm lệnh ghi khi đã biết đang mất kết nối.
        if (!connected) {
            observer.onFailure(RemoteNotificationSource.Failure.CONNECTION);
            return;
        }

        long scope = generation;
        pendingRead.addAll(ids);
        source.markRead(accountKey, Collections.unmodifiableList(ids), failure -> {
            if (!isCurrent(scope)) {
                return;
            }
            pendingRead.removeAll(ids);
            // Trạng thái hiển thị đến từ snapshot, không tự báo đã đọc khi thao tác ghi thất bại.
            if (failure != null) {
                observer.onFailure(failure);
            }
        });
    }

    private void publish() {
        List<JobNotification> snapshot = new ArrayList<>(notifications.size());
        int unreadCount = 0;
        for (JobNotification item : notifications.values()) {
            snapshot.add(copy(item));
            if (!item.isRead()) {
                unreadCount++;
            }
        }
        observer.onNotificationsChanged(Collections.unmodifiableList(snapshot), unreadCount);
    }

    private static JobNotification copy(JobNotification item) {
        return new JobNotification(item.getNotificationId(), item.getTitle(), item.getMessage(),
                item.getTime(), item.isRead());
    }

    private static boolean hasText(String text) {
        return text != null && !text.trim().isEmpty();
    }
}
