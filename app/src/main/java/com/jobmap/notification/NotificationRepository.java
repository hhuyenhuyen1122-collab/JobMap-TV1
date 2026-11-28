
package com.jobmap.notification;

import java.util.ArrayList;
import java.util.List;

public class NotificationRepository {

    // Danh sách thông báo dùng chung trong ứng dụng
    private static final List<JobNotification> notifications =
            new ArrayList<>();

    // Tạo dữ liệu giả một lần
    static {
        notifications.add(new JobNotification(
                "Ứng tuyển thành công",
                "Bạn đã gửi đơn ứng tuyển vị trí IT Support.",
                "14/11/2026 - 09:30",
                false
        ));

        notifications.add(new JobNotification(
                "Lịch phỏng vấn",
                "Công ty XYZ đã mời bạn tham gia phỏng vấn.",
                "13/11/2026 - 15:00",
                false
        ));

        notifications.add(new JobNotification(
                "Cập nhật trạng thái",
                "Đơn ứng tuyển Java Developer đang được xử lý.",
                "12/11/2026 - 10:15",
                true
        ));
    }

    // Lấy danh sách thông báo
    public static synchronized List<JobNotification> getNotifications() {
        return new ArrayList<>(notifications);
    }
    // Interface thông báo khi có dữ liệu mới
    public interface OnNotificationChangedListener {
        void onNotificationChanged();
    }

    // Danh sách Listener đang theo dõi thông báo
    private static final List<OnNotificationChangedListener> listeners =
            new ArrayList<>();

    // Đăng ký theo dõi thông báo
    public static synchronized void addListener(
            OnNotificationChangedListener listener) {

        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    // Hủy đăng ký theo dõi thông báo
    public static synchronized void removeListener(
            OnNotificationChangedListener listener) {

        listeners.remove(listener);
    }

    // Thông báo cho các Listener khi dữ liệu thay đổi
    private static void notifyListeners() {

        for (OnNotificationChangedListener listener :
                new ArrayList<>(listeners)) {

            listener.onNotificationChanged();
        }
    }

    // ==========================================
    // PHẦN MỚI: KIỂM TRA THÔNG BÁO TRÙNG
    // ==========================================

    public static synchronized boolean hasNotification(
            String notificationId) {

        if (notificationId == null) {
            return false;
        }

        for (JobNotification notification : notifications) {

            if (notificationId.equals(
                    notification.getNotificationId())) {

                return true;
            }
        }

        return false;
    }

    // ==========================================
    // PHẦN MỚI: TIẾP NHẬN THÔNG BÁO
    // ==========================================

    // Tiếp nhận thông báo mới
    public static synchronized boolean addNotification(
            JobNotification notification) {

        // Kiểm tra dữ liệu hợp lệ
        if (notification == null
                || notification.getNotificationId() == null
                || notification.getNotificationId().trim().isEmpty()) {

            return false;
        }

        // Kiểm tra thông báo trùng
        if (hasNotification(notification.getNotificationId())) {
            return false;
        }

        // Thêm thông báo mới vào đầu danh sách
        notifications.add(0, notification);

        // Báo cho giao diện cập nhật dữ liệu
        notifyListeners();

        return true;
    }

    // Đánh dấu một thông báo đã đọc
    public static synchronized void markAsRead(
            JobNotification notification) {

        if (notifications.contains(notification)) {
            notification.setRead(true);
        }
    }

    // Đếm số thông báo chưa đọc
    public static synchronized int getUnreadCount() {

        int count = 0;

        for (JobNotification notification : notifications) {

            if (!notification.isRead()) {
                count++;
            }
        }

        return count;
    }

    // Đánh dấu tất cả thông báo đã đọc
    public static synchronized void markAllAsRead() {

        for (JobNotification notification : notifications) {
            notification.setRead(true);
        }
    }

}
