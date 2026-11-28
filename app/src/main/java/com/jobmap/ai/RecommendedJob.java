
package com.jobmap.ai;

import java.util.List;

public class RecommendedJob {

    // Tên công việc
    private String jobTitle;

    // Tên công ty
    private String companyName;

    // Danh sách kỹ năng công việc yêu cầu
    private List<String> requiredSkills;

    // Số năm kinh nghiệm yêu cầu
    private int requiredExperience;

    // Khoảng cách đến công ty (km)
    private double distance;

    // Phần trăm phù hợp với ứng viên
    private int matchScore;

    // Hàm khởi tạo
    public RecommendedJob(String jobTitle,
                          String companyName,
                          List<String> requiredSkills,
                          int requiredExperience,
                          double distance) {

        this.jobTitle = jobTitle;
        this.companyName = companyName;
        this.requiredSkills = requiredSkills;
        this.requiredExperience = requiredExperience;
        this.distance = distance;
        this.matchScore = 0;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getCompanyName() {
        return companyName;
    }

    public List<String> getRequiredSkills() {
        return requiredSkills;
    }

    public int getRequiredExperience() {
        return requiredExperience;
    }

    public double getDistance() {
        return distance;
    }

    public int getMatchScore() {
        return matchScore;
    }

    // Cập nhật điểm sau khi tính toán
    public void setMatchScore(int matchScore) {
        this.matchScore = matchScore;
    }
}
