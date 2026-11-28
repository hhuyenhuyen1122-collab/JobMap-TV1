package com.jobmap.server.model;

import jakarta.persistence.*;

@Entity
@Table(name = "jobs")
public class Job {
    public static final String DRAFT = "DRAFT", OPEN = "OPEN", CLOSED = "CLOSED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String ownerId = "";
    public String code = "";
    public String title = "";
    public String category = "";
    public String levels = "";
    public String jobType = "";
    public int salaryMin;
    public int salaryMax;
    public boolean negotiable;
    public boolean showSalary = true;
    public String address = "";
    public double latitude;
    public double longitude;
    public int radiusKm = 5;
    @Column(length = 4000)
    public String description = "";
    @Column(length = 4000)
    public String requirements = "";
    @Column(length = 2000)
    public String benefits = "";
    public int quantity = 1;
    public long deadline;
    public long postedAt;
    public String status = DRAFT;
    public boolean autoClose;
    public int views;

    // Số liệu tính khi trả về (không lưu DB)
    @Transient
    public int applicantCount;
    @Transient
    public int newCount;
    @Transient
    public double distanceKm;   // chỉ có giá trị ở /api/jobs/nearby
    @Transient
    public String companyName = "";
}
