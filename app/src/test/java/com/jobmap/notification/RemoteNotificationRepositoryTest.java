package com.jobmap.notification;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.jobmap.notification.RemoteNotificationSource.Failure.CONNECTION;
import static com.jobmap.notification.RemoteNotificationSource.Failure.INVALID_DATA;
import static com.jobmap.notification.RemoteNotificationSource.Failure.PERMISSION_DENIED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RemoteNotificationRepositoryTest {

    private final FakeSource source = new FakeSource();
    private final RecordingObserver screen = new RecordingObserver();
    private final RemoteNotificationRepository repository = new RemoteNotificationRepository(source, screen);

    @Test
    public void sameIdUpdatesContentAndCountWithoutAddingAnotherRow() {
        FakeSource.Connection connection = startAccount("A");
        connection.snapshot(item("1", "Bản đầu", false), item("2", "Khác", false));
        assertEquals(2, screen.unread);

        connection.snapshot(item("1", "Bản đầu", false), item("1", "Bản mới", true), item("2", "Khác", false));
        assertEquals(2, screen.rows.size());
        assertEquals("Bản mới", screen.rows.get(0).getTitle());
        assertTrue(screen.rows.get(0).isRead());
        assertEquals(1, screen.unread);

        connection.snapshot(item("2", "Khác", false));
        assertEquals(1, screen.rows.size());
        assertEquals("2", screen.rows.get(0).getNotificationId());
    }

    @Test
    public void ignoresMalformedRowsAndTreatsNullSnapshotAsEmpty() {
        FakeSource.Connection connection = startAccount("A");
        connection.snapshot(null, item(" ", "Sai", false), item("bad", "  ", false), item("1", "Hợp lệ", true));
        assertEquals(1, screen.rows.size());
        assertEquals(0, screen.unread);
        assertEquals(Collections.singletonList(INVALID_DATA), screen.failures);

        connection.observer.onSnapshot(null);
        assertTrue(screen.rows.isEmpty());
        assertEquals(0, screen.unread);
    }

    @Test
    public void markOneAndAllUseCurrentUnreadIdsAndWaitForSnapshot() {
        FakeSource.Connection connection = startAccount("A");
        connection.observer.onConnectionChanged(true);
        connection.snapshot(item("1", "Một", false), item("2", "Hai", false), item("3", "Ba", true));

        repository.markAsRead("1");
        repository.markAsRead("1");
        assertEquals(1, source.writes.size());
        assertEquals(Collections.singletonList("1"), source.writes.get(0).ids);
        assertEquals(2, screen.unread);
        source.writes.get(0).completion.onComplete(null);
        assertEquals(2, screen.unread);
        connection.snapshot(item("1", "Một", true), item("2", "Hai", false), item("4", "Bốn", false));

        repository.markAllAsRead();
        assertEquals(Arrays.asList("2", "4"), source.writes.get(1).ids);
        assertEquals("A", source.writes.get(1).account);
        source.writes.get(1).completion.onComplete(null);
        connection.snapshot(item("1", "Một", true), item("2", "Hai", true), item("4", "Bốn", true));
        assertEquals(0, screen.unread);
        repository.markAllAsRead();
        assertEquals(2, source.writes.size());
    }

    @Test
    public void offlineAndDeniedWritesDoNotChangeStateAndCanBeRetried() {
        FakeSource.Connection connection = startAccount("A");
        connection.snapshot(item("1", "Một", false));
        repository.markAsRead("1");
        assertTrue(source.writes.isEmpty());
        assertEquals(Collections.singletonList(CONNECTION), screen.failures);
        assertEquals(1, screen.unread);

        connection.observer.onConnectionChanged(true);
        repository.markAsRead("1");
        source.writes.get(0).completion.onComplete(PERMISSION_DENIED);
        assertEquals(Arrays.asList(CONNECTION, PERMISSION_DENIED), screen.failures);
        assertEquals(1, screen.unread);
        repository.markAsRead("1");
        assertEquals(2, source.writes.size());

        // Quyền đọc bị từ chối thì không tiếp tục hiển thị snapshot cũ.
        connection.observer.onFailure(PERMISSION_DENIED);
        assertTrue(screen.rows.isEmpty());
        assertEquals(0, screen.unread);
    }

    @Test
    public void stopDetachesOnceAndRestartIgnoresPreviousCallbacksForSameAccount() {
        FakeSource.Connection old = startAccount("A");
        repository.start();
        assertEquals(1, source.connections.size());
        repository.stop();
        repository.stop();
        assertEquals(1, old.cancellations);
        repository.start();
        FakeSource.Connection current = source.connections.get(1);
        current.snapshot(item("2", "Mới", false));
        old.snapshot(item("1", "Cũ", false));
        old.observer.onConnectionChanged(true);
        assertEquals("2", screen.rows.get(0).getNotificationId());
        assertFalse(screen.connected);
    }

    @Test
    public void switchingAccountAndLogoutRejectLateSnapshotAndWriteErrors() {
        FakeSource.Connection old = startAccount("A");
        old.observer.onConnectionChanged(true);
        old.snapshot(item("1", "Tài khoản A", false));
        repository.markAsRead("1");

        repository.setAccountKey("B");
        assertEquals(1, old.cancellations);
        assertTrue(screen.rows.isEmpty());
        assertEquals(0, screen.unread);
        assertFalse(screen.connected);
        FakeSource.Connection current = source.connections.get(1);
        assertEquals("B", current.account);
        current.snapshot(item("1", "Tài khoản B", false));
        old.snapshot(item("1", "Dữ liệu đến trễ từ A", true));
        source.writes.get(0).completion.onComplete(PERMISSION_DENIED);
        assertEquals("Tài khoản B", screen.rows.get(0).getTitle());
        assertEquals(1, screen.unread);
        assertTrue(screen.failures.isEmpty());

        repository.setAccountKey(null);
        current.snapshot(item("2", "Dữ liệu đến sau đăng xuất", false));
        repository.markAllAsRead();
        assertEquals(1, current.cancellations);
        assertTrue(screen.rows.isEmpty());
        assertEquals(1, source.writes.size());
    }

    @Test
    public void viewLifecycleStartsAndDetachesWithoutAnyFirebaseInstance() {
        TestViewOwner owner = new TestViewOwner();
        RemoteNotificationRepository bound = RemoteNotificationRepository.forView(owner, source, screen);
        bound.setAccountKey("A");
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_CREATE);
        assertTrue(source.connections.isEmpty());

        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START);
        FakeSource.Connection first = source.connections.get(0);
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP);
        assertEquals(1, first.cancellations);

        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START);
        FakeSource.Connection second = source.connections.get(1);
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY);
        assertEquals(1, second.cancellations);
        assertEquals(0, owner.lifecycle.getObserverCount());
        second.snapshot(item("1", "Đến sau khi hủy view", false));
        assertTrue(screen.rows.isEmpty());
    }

    private FakeSource.Connection startAccount(String key) {
        repository.setAccountKey(key);
        assertTrue(source.connections.isEmpty());
        repository.start();
        return source.connections.get(0);
    }

    private static JobNotification item(String id, String title, boolean read) {
        return new JobNotification(id, title, null, null, read);
    }

    private static final class TestViewOwner implements LifecycleOwner {
        private final LifecycleRegistry lifecycle = LifecycleRegistry.createUnsafe(this);

        @Override
        public Lifecycle getLifecycle() {
            return lifecycle;
        }
    }

    private static final class RecordingObserver implements RemoteNotificationRepository.Observer {
        List<JobNotification> rows;
        int unread;
        boolean connected;
        final List<RemoteNotificationSource.Failure> failures = new ArrayList<>();

        @Override
        public void onNotificationsChanged(List<JobNotification> notifications, int unreadCount) {
            rows = notifications;
            unread = unreadCount;
        }

        @Override
        public void onConnectionChanged(boolean connected) {
            this.connected = connected;
        }

        @Override
        public void onFailure(RemoteNotificationSource.Failure failure) {
            failures.add(failure);
        }
    }

    private static final class FakeSource implements RemoteNotificationSource {
        final List<Connection> connections = new ArrayList<>();
        final List<Write> writes = new ArrayList<>();

        @Override
        public Subscription listen(String accountKey, Observer observer) {
            Connection connection = new Connection(accountKey, observer);
            connections.add(connection);
            return () -> connection.cancellations++;
        }

        @Override
        public void markRead(String accountKey, List<String> notificationIds, Completion completion) {
            writes.add(new Write(accountKey, new ArrayList<>(notificationIds), completion));
        }

        private static final class Connection {
            final String account;
            final Observer observer;
            int cancellations;

            Connection(String account, Observer observer) {
                this.account = account;
                this.observer = observer;
            }

            void snapshot(JobNotification... items) {
                // Có thể phát callback sau cancel để mô phỏng tác vụ đã xếp hàng.
                observer.onSnapshot(Arrays.asList(items));
            }
        }

        private static final class Write {
            final String account;
            final List<String> ids;
            final Completion completion;

            Write(String account, List<String> ids, Completion completion) {
                this.account = account;
                this.ids = ids;
                this.completion = completion;
            }
        }
    }
}
