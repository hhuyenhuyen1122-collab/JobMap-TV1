
package com.jobmap.review;

public class Review {

    // ID đơn ứng tuyển được đánh giá
    private long applicationId;

    // Số sao đánh giá (1 - 5)
    private int rating;

    // Nội dung nhận xét
    private String comment;

    // Ngày đánh giá
    private String reviewDate;

    // Hàm khởi tạo
    public Review(long applicationId,
                  int rating,
                  String comment,
                  String reviewDate) {

        this.applicationId = applicationId;
        this.rating = rating;
        this.comment = comment;
        this.reviewDate = reviewDate;
    }

    public long getApplicationId() {
        return applicationId;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public String getReviewDate() {
        return reviewDate;
    }
}
