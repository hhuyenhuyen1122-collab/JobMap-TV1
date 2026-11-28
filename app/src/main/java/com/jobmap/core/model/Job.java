package com.jobmap.core.model;

import java.io.Serializable;

/** Tin tuyển dụng. */
public class Job implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String DRAFT = "DRAFT";    // nháp, chưa hiển thị
    public static final String OPEN = "OPEN";      // đang tuyển
    public static final String CLOSED = "CLOSED";  // đã đóng

    public long id;
    public String ownerId = "";
    public String code = "";          // mã tin hiển thị, vd TD-1002
    public String title = "";
    public String category = "";
    public String levels = "";        // các cấp bậc, ngăn cách bằng dấu phẩy
    public String jobType = "";       // Toàn thời gian / Bán thời gian / Thực tập / Remote
    public int salaryMin;             // đơn vị: triệu VNĐ / tháng
    public int salaryMax;
    public boolean negotiable;
    public boolean showSalary = true;
    public String address = "";
    public double latitude;
    public double longitude;
    public int radiusKm = 5;
    public String description = "";
    public String requirements = "";
    public String benefits = "";
    public int quantity = 1;
    public long deadline;             // mili-giây
    public long postedAt;
    public String status = DRAFT;
    public boolean autoClose;
    public int views;

    // Các số liệu tính từ bảng ứng viên (do Repository điền)
    public int applicantCount;
    public int newCount;
    public double distanceKm;      // chỉ có giá trị khi lấy từ /api/jobs/nearby
    public String companyName = ""; // tên công ty (server điền)

    public String getSalaryText() {
        if (negotiable) return "Thỏa thuận";
        return salaryMin + " - " + salaryMax + " triệu VNĐ";
    }

    public String getStatusLabel() {
        if (OPEN.equals(status)) return "Đang tuyển";
        if (CLOSED.equals(status)) return "Đã đóng";
        return "Nháp";
    }

    /** Số ngày còn lại tới hạn nộp hồ sơ; âm nếu đã quá hạn. */
    public int getDaysLeft() {
        long diff = deadline - System.currentTimeMillis();
        return (int) Math.ceil(diff / 86400000.0);
    }
}
