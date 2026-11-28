
package com.jobmap.notification;

import java.util.UUID;

public class JobNotification {

    // ID riêng của mỗi thông báo
    private String notificationId;

    // Tiêu đề thông báo
    private String title;

    // Nội dung thông báo
    private String message;

    // Thời gian nhận thông báo
    private String time;

    // Trạng thái đã đọc
    private boolean isRead;

    // Constructor rỗng để chuẩn bị đọc dữ liệu Firebase
    public JobNotification() {
    }

    // Constructor cũ dành cho dữ liệu mẫu
    public JobNotification(String title, String message,
                           String time, boolean isRead) {

        // Tự tạo ID cho thông báo local
        this.notificationId = UUID.randomUUID().toString();

        this.title = title;
        this.message = message;
        this.time = time;
        this.isRead = isRead;
    }

    // Constructor dành cho thông báo có ID từ Server
    public JobNotification(String notificationId,
                           String title, String message,
                           String time, boolean isRead) {

        this.notificationId = notificationId;
        this.title = title;
        this.message = message;
        this.time = time;
        this.isRead = isRead;
    }

    // Lấy ID thông báo
    public String getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(String notificationId) {
        this.notificationId = notificationId;
    }

    // Lấy và cập nhật tiêu đề
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    // Lấy và cập nhật nội dung
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    // Lấy và cập nhật thời gian
    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    // Kiểm tra thông báo đã đọc chưa
    public boolean isRead() {
        return isRead;
    }

    // Cập nhật trạng thái đã đọc
    public void setRead(boolean read) {
        isRead = read;
    }
}
