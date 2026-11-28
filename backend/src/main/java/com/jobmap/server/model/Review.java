package com.jobmap.server.model;

import jakarta.persistence.*;

/** Đánh giá của nhà tuyển dụng dành cho một ứng viên (mỗi cặp ứng viên - nhà tuyển dụng chỉ có một đánh giá). */
@Entity
@Table(name = "reviews")
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public long applicantId;
    public long jobId;
    public String ownerId = "";
    public int skillRating;            // 1..5 chuyên môn
    public int communicationRating;    // 1..5 giao tiếp
    public int attitudeRating;         // 1..5 thái độ
    public double rating;              // trung bình 3 tiêu chí, server tự tính
    public boolean recommend;          // đề xuất tuyển
    @Column(length = 1000)
    public String comment = "";
    public long createdAt;
}
