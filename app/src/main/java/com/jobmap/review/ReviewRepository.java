
package com.jobmap.review;

import java.util.ArrayList;
import java.util.List;

public class ReviewRepository {

    // Danh sách lưu đánh giá tạm thời
    private static final List<Review> reviews = new ArrayList<>();

    // Kiểm tra đơn ứng tuyển đã được đánh giá chưa
    public static synchronized boolean hasReviewed(long applicationId) {
        for (Review review : reviews) {
            if (review.getApplicationId() == applicationId) {
                return true;
            }
        }
        return false;
    }

    // Kiểm tra trùng và thêm đánh giá trong cùng một thao tác.
    public static synchronized boolean addReview(Review review) {

        // Kiểm tra dữ liệu đánh giá
        if (review == null || review.getApplicationId() <= 0
                || review.getComment() == null || review.getComment().trim().isEmpty()) {
            return false;
        }

        // Kiểm tra số sao hợp lệ từ 1 đến 5
        if (review.getRating() < 1 || review.getRating() > 5) {
            return false;
        }

        // Không cho phép đánh giá trùng đơn ứng tuyển
        if (hasReviewed(review.getApplicationId())) {
            return false;
        }

        // Lưu đánh giá vào danh sách
        reviews.add(review);

        return true;
    }

    // Lấy danh sách tất cả đánh giá
    public static synchronized List<Review> getReviews() {
        return new ArrayList<>(reviews);
    }
}
