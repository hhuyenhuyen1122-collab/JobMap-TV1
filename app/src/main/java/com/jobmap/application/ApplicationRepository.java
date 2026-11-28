
package com.jobmap.application;

import java.util.ArrayList;
import java.util.List;

public class ApplicationRepository {

    // Danh sách đơn dùng chung trong ứng dụng
    private static final List<Application> applications =
            new ArrayList<>();

    // Chỉ tạo dữ liệu mẫu một lần
    static {
        applications.add(new Application(
                "Nhân viên IT Support",
                "Công ty ABC",
                "Ngày ứng tuyển: 14/11/2026",
                "Đang xử lý"));

        applications.add(new Application(
                "Java Developer Intern",
                "Công ty XYZ",
                "Ngày ứng tuyển: 12/11/2026",
                "Phỏng vấn"));

        applications.add(new Application(
                "Software Tester Intern",
                "Công ty DEF",
                "Ngày ứng tuyển: 10/11/2026",
                "Đã ứng tuyển"));
    }

    // Lấy danh sách đơn ứng tuyển
    public static List<Application> getApplications() {
        return new ArrayList<>(applications);
    }

    // Thêm đơn ứng tuyển mới
    public static void addApplication(Application application) {
        applications.add(0, application);
    }

    // Rút đúng đơn ứng tuyển được chọn
    public static boolean withdrawApplication(Application selected) {

        // Duyệt danh sách đơn gốc
        for (Application application : applications) {

            // Kiểm tra đúng đối tượng được chọn
            if (application == selected) {

                // Chỉ cho rút đơn chưa đến giai đoạn phỏng vấn
                if (application.canWithdraw()) {

                    application.setStatus("Đã rút");
                    return true;
                }

                return false;
            }
        }

        return false;
    }

    // Kiểm tra đơn thực tế trong phiên trước khi mở hoặc lưu đánh giá mẫu.
    public static boolean canReviewApplication(long applicationId) {
        for (Application application : applications) {
            if (application.getApplicationId() == applicationId) {
                return application.canReview();
            }
        }
        return false;
    }

}
