package com.jobmap.server.web;

import com.jobmap.server.model.Applicant;
import com.jobmap.server.model.Review;
import com.jobmap.server.repo.ApplicantRepository;
import com.jobmap.server.repo.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Nhà tuyển dụng đánh giá ứng viên (3 tiêu chí 1-5 sao + nhận xét + đề xuất tuyển). */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {
    private final ReviewRepository reviews;
    private final ApplicantRepository applicants;

    public ReviewController(ReviewRepository reviews, ApplicantRepository applicants) {
        this.reviews = reviews;
        this.applicants = applicants;
    }

    /** GET /api/reviews?applicantId=  hoặc  ?ownerId=  */
    @GetMapping
    public List<Review> list(@RequestParam(defaultValue = "0") long applicantId,
                             @RequestParam(defaultValue = "") String ownerId) {
        if (applicantId > 0) {
            List<Review> l = reviews.findByApplicantIdOrderByCreatedAtDesc(applicantId);
            if (!ownerId.isEmpty()) l.removeIf(r -> !r.ownerId.equals(ownerId));
            return l;
        }
        if (!ownerId.isEmpty()) return reviews.findByOwnerIdOrderByCreatedAtDesc(ownerId);
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần applicantId hoặc ownerId");
    }

    private static boolean valid(int v) {
        return v >= 1 && v <= 5;
    }

    /** Tạo mới hoặc cập nhật đánh giá (mỗi ứng viên - nhà tuyển dụng một đánh giá). */
    @PostMapping
    public Review save(@RequestBody Review b) {
        if (!valid(b.skillRating) || !valid(b.communicationRating) || !valid(b.attitudeRating))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Điểm đánh giá phải từ 1 đến 5");
        Applicant a = applicants.findById(b.applicantId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hồ sơ ứng viên không tồn tại"));
        if (!a.ownerId.equals(b.ownerId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không phải chủ tin của hồ sơ này");

        Review r = reviews.findByApplicantIdAndOwnerId(b.applicantId, b.ownerId).orElseGet(Review::new);
        r.applicantId = b.applicantId;
        r.jobId = a.jobId;
        r.ownerId = b.ownerId;
        r.skillRating = b.skillRating;
        r.communicationRating = b.communicationRating;
        r.attitudeRating = b.attitudeRating;
        r.rating = Math.round((b.skillRating + b.communicationRating + b.attitudeRating) / 3.0 * 10) / 10.0;
        r.recommend = b.recommend;
        r.comment = b.comment == null ? "" : b.comment;
        r.createdAt = System.currentTimeMillis();
        return reviews.save(r);
    }
}
