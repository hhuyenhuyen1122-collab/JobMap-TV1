package com.jobmap.job.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Việc làm. Khớp với JobSummary/JobDetail trong tài liệu API và bảng jobs trong ERD.
 * Implements Serializable để truyền qua Intent (bài Intent + Serializable).
 * Tên trường trùng tên JSON của server để Gson tự chuyển đổi.
 * distanceKm = -1 nghĩa là chưa biết khoảng cách; matchPercent = 0 nghĩa là không có điểm AI.
 */
public class Job implements Serializable {
    private static final long serialVersionUID = 1L;

    private long id;
    private String title;
    private String companyName;
    private String companyLogoUrl;
    private long companyId;
    private String companyAddress;
    private double companyRating;
    private double salaryMin;
    private double salaryMax;
    private String jobType;
    private String workMode;
    private String experienceLevel;
    private String industry;
    private String address;
    private double lat;
    private double lng;
    private double distanceKm = -1;
    private String postedAt;
    private String deadline;
    private String description;
    private String requirements;
    private String benefits;
    private int matchPercent;
    private List<String> tags = new ArrayList<>();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getCompanyLogoUrl() { return companyLogoUrl; }
    public void setCompanyLogoUrl(String companyLogoUrl) { this.companyLogoUrl = companyLogoUrl; }
    public long getCompanyId() { return companyId; }
    public void setCompanyId(long companyId) { this.companyId = companyId; }
    public String getCompanyAddress() { return companyAddress; }
    public void setCompanyAddress(String companyAddress) { this.companyAddress = companyAddress; }
    public double getCompanyRating() { return companyRating; }
    public void setCompanyRating(double companyRating) { this.companyRating = companyRating; }
    public double getSalaryMin() { return salaryMin; }
    public void setSalaryMin(double salaryMin) { this.salaryMin = salaryMin; }
    public double getSalaryMax() { return salaryMax; }
    public void setSalaryMax(double salaryMax) { this.salaryMax = salaryMax; }
    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }
    public String getWorkMode() { return workMode; }
    public void setWorkMode(String workMode) { this.workMode = workMode; }
    public String getExperienceLevel() { return experienceLevel; }
    public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }
    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
    public String getPostedAt() { return postedAt; }
    public void setPostedAt(String postedAt) { this.postedAt = postedAt; }
    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRequirements() { return requirements; }
    public void setRequirements(String requirements) { this.requirements = requirements; }
    public String getBenefits() { return benefits; }
    public void setBenefits(String benefits) { this.benefits = benefits; }
    public int getMatchPercent() { return matchPercent; }
    public void setMatchPercent(int matchPercent) { this.matchPercent = matchPercent; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }

    /** Thêm một nhãn (tag) và trả về chính đối tượng, dùng khi dựng dữ liệu mẫu. */
    public Job tag(String tag) { this.tags.add(tag); return this; }
    public Job copy() {
        Job c = new Job();
        c.id = id; c.title = title; c.companyName = companyName; c.companyLogoUrl = companyLogoUrl;
        c.companyId = companyId; c.companyAddress = companyAddress; c.companyRating = companyRating;
        c.salaryMin = salaryMin; c.salaryMax = salaryMax; c.jobType = jobType; c.workMode = workMode;
        c.experienceLevel = experienceLevel; c.industry = industry; c.address = address;
        c.lat = lat; c.lng = lng; c.distanceKm = distanceKm; c.postedAt = postedAt; c.deadline = deadline;
        c.description = description; c.requirements = requirements; c.benefits = benefits;
        c.matchPercent = matchPercent; c.tags = new ArrayList<>(tags);
        return c;
    }
}
