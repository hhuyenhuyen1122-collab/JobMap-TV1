package com.jobmap.job.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Bộ lọc tìm kiếm việc làm, truyền giữa các màn hình bằng Intent (Serializable).
 * Đơn vị lương: triệu đồng/tháng.
 */
public class JobFilter implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String SORT_NEWEST = "NEWEST";
    public static final String SORT_DISTANCE = "DISTANCE";
    public static final String SORT_SALARY = "SALARY";

    // Khóa các khoảng lương hiển thị ở màn Bộ lọc
    public static final String SALARY_ALL = "ALL";
    public static final String SALARY_UNDER_10 = "UNDER_10";
    public static final String SALARY_10_15 = "10_15";
    public static final String SALARY_15_25 = "15_25";
    public static final String SALARY_25_40 = "25_40";
    public static final String SALARY_OVER_40 = "OVER_40";
    public static final String SALARY_NEGOTIABLE = "NEGOTIABLE";

    private String keyword = "";
    private double radiusKm = 0;                 // 0 = toàn thành phố
    private String area = "";                    // khu vực ưu tiên (Quận 1, ...)
    private String salaryKey = SALARY_ALL;
    private List<String> experiences = new ArrayList<>(); // NONE, UNDER_1, 1_TO_3, 3_TO_5, MANAGER
    private List<String> jobTypes = new ArrayList<>();    // FULL_TIME, PART_TIME
    private List<String> workModes = new ArrayList<>();   // HYBRID, REMOTE
    private List<String> industries = new ArrayList<>();
    private String sortBy = SORT_NEWEST;

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword == null ? "" : keyword; }
    public double getRadiusKm() { return radiusKm; }
    public void setRadiusKm(double radiusKm) { this.radiusKm = radiusKm; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area == null ? "" : area; }
    public String getSalaryKey() { return salaryKey; }
    public void setSalaryKey(String salaryKey) { this.salaryKey = salaryKey; }
    public List<String> getExperiences() { return experiences; }
    public List<String> getJobTypes() { return jobTypes; }
    public List<String> getWorkModes() { return workModes; }
    public List<String> getIndustries() { return industries; }
    public String getSortBy() { return sortBy; }
    public void setSortBy(String sortBy) { this.sortBy = sortBy; }

    /** Lương tối thiểu (triệu) theo khoảng đã chọn, null = không lọc. */
    public Double getSalaryMin() {
        switch (salaryKey) {
            case SALARY_UNDER_10: return 0.0;
            case SALARY_10_15: return 10.0;
            case SALARY_15_25: return 15.0;
            case SALARY_25_40: return 25.0;
            case SALARY_OVER_40: return 40.0;
            default: return null;
        }
    }

    /** Lương tối đa (triệu) theo khoảng đã chọn, null = không giới hạn. */
    public Double getSalaryMax() {
        switch (salaryKey) {
            case SALARY_UNDER_10: return 10.0;
            case SALARY_10_15: return 15.0;
            case SALARY_15_25: return 25.0;
            case SALARY_25_40: return 40.0;
            default: return null;
        }
    }

    /** Số điều kiện lọc đang bật (hiện trên huy hiệu của nút lọc). */
    public int activeCount() {
        int n = 0;
        if (radiusKm > 0) n++;
        if (!area.isEmpty()) n++;
        if (!SALARY_ALL.equals(salaryKey)) n++;
        n += experiences.size() + jobTypes.size() + workModes.size() + industries.size();
        return n;
    }

    /** Các nhãn tóm tắt để hiện thành chip phía trên danh sách kết quả. */
    public List<String> summaryLabels() {
        List<String> labels = new ArrayList<>();
        if (!keyword.isEmpty()) labels.add(keyword);
        if (!area.isEmpty() && radiusKm > 0) labels.add(area + " (+" + formatKm(radiusKm) + ")");
        else if (!area.isEmpty()) labels.add(area);
        else if (radiusKm > 0) labels.add("Bán kính " + formatKm(radiusKm));
        String salary = salaryLabel(salaryKey);
        if (salary != null) labels.add(salary);
        for (String t : jobTypes) labels.add("FULL_TIME".equals(t) ? "Toàn thời gian" : "Bán thời gian");
        for (String w : workModes) labels.add("HYBRID".equals(w) ? "Linh hoạt (Hybrid)" : "Làm từ xa");
        labels.addAll(industries);
        return labels;
    }

    public static String salaryLabel(String key) {
        switch (key) {
            case SALARY_UNDER_10: return "Dưới 10 triệu";
            case SALARY_10_15: return "10 - 15 triệu";
            case SALARY_15_25: return "15 - 25 triệu";
            case SALARY_25_40: return "25 - 40 triệu";
            case SALARY_OVER_40: return "Trên 40 triệu";
            case SALARY_NEGOTIABLE: return "Thỏa thuận";
            default: return null;
        }
    }

    private static String formatKm(double km) {
        return (km == Math.floor(km)) ? ((int) km) + "km" : km + "km";
    }

    public JobFilter copy() {
        JobFilter f = new JobFilter();
        f.keyword = keyword; f.radiusKm = radiusKm; f.area = area; f.salaryKey = salaryKey; f.sortBy = sortBy;
        f.experiences = new ArrayList<>(experiences);
        f.jobTypes = new ArrayList<>(jobTypes);
        f.workModes = new ArrayList<>(workModes);
        f.industries = new ArrayList<>(industries);
        return f;
    }
}
