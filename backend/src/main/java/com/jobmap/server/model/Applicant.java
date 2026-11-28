package com.jobmap.server.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "applicants")
public class Applicant {
    public static final String NEW = "NEW", APPROVED = "APPROVED", INTERVIEW = "INTERVIEW",
            HIRED = "HIRED", REJECTED = "REJECTED";
    public static final String[] ALL = {NEW, APPROVED, INTERVIEW, HIRED, REJECTED};

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public long jobId;
    public String candidateId = "";    // uid người tìm việc nộp hồ sơ (để xem "việc đã ứng tuyển")
    public String ownerId = "";        // chủ tin (tự điền từ Job khi nộp hồ sơ)
    public String name = "";
    public String title = "";
    public String email = "";
    public String phone = "";
    public String address = "";
    public String education = "";
    public double experienceYears;
    public int expectedSalary;
    @Column(length = 1000)
    public String skills = "";
    public int aiScore;
    @Column(length = 1000)
    public String aiStrength = "";
    @Column(length = 1000)
    public String aiConcern = "";
    public String status = NEW;
    public long appliedAt;
    public String interviewTime = "";
    public String cvUri = "";          // đường dẫn tương đối: /api/applicants/{id}/cv (rỗng nếu chưa có CV)
    public String cvName = "";
    @Column(length = 2000)
    public String summary = "";

    @JsonIgnore
    public String cvFile = "";         // tên file thật trên đĩa, không trả ra ngoài

    @Transient
    public String jobTitle = "";
}
