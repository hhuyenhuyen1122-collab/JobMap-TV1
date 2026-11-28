
package com.jobmap.application;

public class Application {

    // Biến tạo ID tự động cho dữ liệu demo
    private static long nextId = 1;

    // ID riêng của mỗi đơn ứng tuyển
    private long applicationId;

    private String jobTitle;
    private String companyName;
    private String applicationDate;
    private String status;
    private final String cvName;

    // Hàm khởi tạo đơn ứng tuyển
    public Application(String jobTitle, String companyName,
                       String applicationDate, String status) {
        this(jobTitle, companyName, applicationDate, status, null);
    }

    // Lưu tên CV mẫu cùng đơn. Các đơn tạo sẵn có thể không có thông tin CV.
    public Application(String jobTitle, String companyName,
                       String applicationDate, String status, String cvName) {
        // Tự động cấp ID cho mỗi đơn mới
        this.applicationId = nextId++;

        this.jobTitle = jobTitle;
        this.companyName = companyName;
        this.applicationDate = applicationDate;
        this.status = status;
        this.cvName = cvName;
    }

    // Lấy ID đơn ứng tuyển
    public long getApplicationId() {
        return applicationId;
    }

    // Lấy tên vị trí ứng tuyển
    public String getJobTitle() {
        return jobTitle;
    }

    // Lấy tên công ty
    public String getCompanyName() {
        return companyName;
    }

    // Lấy ngày ứng tuyển
    public String getApplicationDate() {
        return applicationDate;
    }

    // Lấy trạng thái đơn
    public String getStatus() {
        return status;
    }

    public String getCvName() {
        return cvName;
    }

    // Dùng chung điều kiện hiện tại ở giao diện và khi xử lý đơn.
    public boolean canWithdraw() {
        return "Đã ứng tuyển".equals(status) || "Đang xử lý".equals(status);
    }

    public boolean canReview() {
        return "Đã ứng tuyển".equals(status) || "Phỏng vấn".equals(status);
    }

    // Cập nhật trạng thái đơn ứng tuyển
    public void setStatus(String status) {
        this.status = status;
    }
}
