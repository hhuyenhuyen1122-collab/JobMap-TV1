package com.jobmap.notification;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class RtdbNotificationSource implements RemoteNotificationSource {

    /** TV3 cung cấp đường dẫn, thứ tự truy vấn, ánh xạ trường và cách lưu trạng thái đọc. */
    public interface Contract {
        Query notificationsQuery(FirebaseDatabase database, String accountKey);
        JobNotification decodeNotification(DataSnapshot child);
        ReadUpdate readUpdate(FirebaseDatabase database, String accountKey, List<String> notificationIds);
    }

    public static final class ReadUpdate {
        private final DatabaseReference reference;
        private final Map<String, Object> values;

        public ReadUpdate(DatabaseReference reference, Map<String, Object> values) {
            this.reference = Objects.requireNonNull(reference);
            this.values = new HashMap<>(values);
            if (this.values.isEmpty()) {
                throw new IllegalArgumentException("Read update is empty");
            }
            for (Map.Entry<String, Object> entry : this.values.entrySet()) {
                String path = entry.getKey();
                // Đánh dấu đã đọc chỉ cập nhật trường, không thay cả nút hoặc xóa dữ liệu.
                if (path == null || path.trim().isEmpty() || path.startsWith("/") || entry.getValue() == null) {
                    throw new IllegalArgumentException("Read update must use a relative path and a nonnull value");
                }
            }
        }
    }

    private final FirebaseDatabase database;
    private final Contract contract;

    public RtdbNotificationSource(FirebaseDatabase database, Contract contract) {
        // Chỉ giữ cấu hình. Kết nối được dùng khi bên tích hợp chủ động gọi listen hoặc markRead.
        this.database = Objects.requireNonNull(database);
        this.contract = Objects.requireNonNull(contract);
    }

    @Override
    public Subscription listen(String accountKey, Observer observer) {
        Query query;
        DatabaseReference info;
        try {
            query = Objects.requireNonNull(contract.notificationsQuery(database, accountKey));
            // Đây là đường dẫn trạng thái kết nối của Firebase, không phải schema nghiệp vụ.
            info = database.getReference(".info/connected");
        } catch (RuntimeException invalidConfiguration) {
            observer.onFailure(Failure.INVALID_CONFIGURATION);
            return () -> { };
        }

        ValueEventListener notifications = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<JobNotification> decoded = new ArrayList<>();
                boolean invalid = false;
                for (DataSnapshot child : snapshot.getChildren()) {
                    try {
                        JobNotification item = contract.decodeNotification(child);
                        if (item == null) {
                            invalid = true;
                        } else {
                            decoded.add(item);
                        }
                    } catch (RuntimeException invalidChild) {
                        // Một bản ghi lỗi không làm mất các bản ghi còn lại.
                        invalid = true;
                    }
                }
                observer.onSnapshot(decoded);
                if (invalid) {
                    observer.onFailure(Failure.INVALID_DATA);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                observer.onFailure(classifyError(error));
            }
        };
        ValueEventListener connection = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                observer.onConnectionChanged(Boolean.TRUE.equals(snapshot.getValue()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                observer.onFailure(classifyError(error));
            }
        };

        boolean notificationsAttached = false;
        try {
            query.addValueEventListener(notifications);
            notificationsAttached = true;
            info.addValueEventListener(connection);
        } catch (RuntimeException invalidRegistration) {
            if (notificationsAttached) {
                query.removeEventListener(notifications);
            }
            observer.onFailure(Failure.INVALID_CONFIGURATION);
            return () -> { };
        }
        // Gỡ đúng hai listener đã đăng ký khi màn hình dừng hoặc tài khoản thay đổi.
        return () -> {
            query.removeEventListener(notifications);
            info.removeEventListener(connection);
        };
    }

    @Override
    public void markRead(String accountKey, List<String> notificationIds, Completion completion) {
        try {
            ReadUpdate update = contract.readUpdate(database, accountKey, notificationIds);
            // Cập nhật một hoặc nhiều trường trong cùng thao tác, theo đường dẫn TV3 cung cấp.
            update.reference.updateChildren(update.values,
                    (error, reference) -> completion.onComplete(error == null ? null : classifyError(error)));
        } catch (RuntimeException invalidUpdate) {
            completion.onComplete(Failure.INVALID_CONFIGURATION);
        }
    }

    static Failure classifyError(DatabaseError error) {
        switch (error.getCode()) {
            case DatabaseError.PERMISSION_DENIED:
            case DatabaseError.EXPIRED_TOKEN:
            case DatabaseError.INVALID_TOKEN:
                return Failure.PERMISSION_DENIED;
            case DatabaseError.DISCONNECTED:
            case DatabaseError.NETWORK_ERROR:
            case DatabaseError.UNAVAILABLE:
                return Failure.CONNECTION;
            default:
                return Failure.UNKNOWN;
        }
    }
}
