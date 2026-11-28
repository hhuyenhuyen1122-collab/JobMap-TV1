package com.jobmap.core.model;

import java.io.Serializable;

/**
 * Hồ sơ ứng viên đã nộp vào một tin tuyển dụng.
 * Module người tìm việc gọi EmployerRepository.insertApplicant(...) để đẩy hồ sơ vào đây.
 */
public class Applicant implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String NEW = "NEW";
    public static final String APPROVED = "APPROVED";
    public static final String INTERVIEW = "INTERVIEW";
    public static final String HIRED = "HIRED";
    public static final String REJECTED = "REJECTED";

    public static final String[] ALL = {NEW, APPROVED, INTERVIEW, HIRED, REJECTED};
    public static final String[] LABELS = {"Mới nộp", "Đã duyệt hồ sơ", "Hẹn phỏng vấn", "Đã tuyển", "Từ chối"};

    public long id;
    public long jobId;
    public String candidateId = "";    // uid người tìm việc đã nộp hồ sơ (Firebase uid) - dùng cho "việc đã ứng tuyển"
    public String name = "";
    public String title = "";          // vị trí / chức danh hiện tại
    public String email = "";
    public String phone = "";
    public String address = "";
    public String education = "";
    public double experienceYears;
    public int expectedSalary;         // triệu VNĐ / tháng
    public String skills = "";         // ngăn cách bằng dấu phẩy
    public int aiScore;                // 0..100, do hàm chấm điểm AI của module khác tính
    public String aiStrength = "";
    public String aiConcern = "";
    public String status = NEW;
    public long appliedAt;
    public String interviewTime = "";  // chuỗi "dd/MM/yyyy HH:mm"
    public String cvUri = "";          // content://, file:// hoặc http(s)://
    public String cvName = "";
    public String summary = "";        // tóm tắt kinh nghiệm

    // Điền khi truy vấn JOIN
    public String jobTitle = "";

    public static int indexOf(String status) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(status)) return i;
        return 0;
    }

    public static String labelOf(String status) {
        return LABELS[indexOf(status)];
    }
}
