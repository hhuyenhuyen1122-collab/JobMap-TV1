package com.jobmap.notification;

import java.util.List;

/** Nguồn thông báo theo tài khoản. Gọi và trả callback trên luồng chính. */
public interface RemoteNotificationSource {

    enum Failure {
        INVALID_CONFIGURATION, INVALID_DATA, PERMISSION_DENIED, CONNECTION, UNKNOWN
    }

    interface Subscription {
        void cancel();
    }

    interface Observer {
        void onSnapshot(List<JobNotification> notifications);
        void onConnectionChanged(boolean connected);
        void onFailure(Failure failure);
    }

    interface Completion {
        // Giá trị null nghĩa là ghi thành công. Danh sách vẫn cập nhật qua listener.
        void onComplete(Failure failure);
    }

    Subscription listen(String accountKey, Observer observer);

    void markRead(String accountKey, List<String> notificationIds, Completion completion);
}
