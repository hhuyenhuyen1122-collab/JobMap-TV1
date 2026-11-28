package com.jobmap.core.model;

import java.io.Serializable;

/** Đánh giá của nhà tuyển dụng dành cho ứng viên (khớp với entity Review của server). */
public class Review implements Serializable {
    private static final long serialVersionUID = 1L;

    public long id;
    public long applicantId;
    public long jobId;
    public String ownerId = "";
    public int skillRating;           // 1..5 chuyên môn
    public int communicationRating;   // 1..5 giao tiếp
    public int attitudeRating;        // 1..5 thái độ
    public double rating;             // trung bình, server tính
    public boolean recommend;         // đề xuất tuyển
    public String comment = "";
    public long createdAt;
}
