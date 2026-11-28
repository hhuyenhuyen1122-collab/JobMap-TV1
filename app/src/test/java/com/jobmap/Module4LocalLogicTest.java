package com.jobmap;

import com.jobmap.ai.MatchingEngine;
import com.jobmap.ai.RecommendRepository;
import com.jobmap.ai.RecommendedJob;
import com.jobmap.application.Application;
import com.jobmap.application.ApplicationRepository;
import com.jobmap.review.Review;
import com.jobmap.review.ReviewRepository;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class Module4LocalLogicTest {

    @Test
    public void submittedApplicationKeepsCvAndCanOnlyBeWithdrawnOnce() {
        Application submitted = new Application("Android", "JobMap", "01/01", "Đã ứng tuyển", "CV mẫu");
        ApplicationRepository.addApplication(submitted);

        // Dữ liệu ghi vào lịch sử vẫn giữ lựa chọn CV và cập nhật trên cùng đơn.
        assertEquals("CV mẫu", ApplicationRepository.getApplications().get(0).getCvName());
        assertTrue(ApplicationRepository.canReviewApplication(submitted.getApplicationId()));
        assertTrue(ApplicationRepository.withdrawApplication(submitted));
        assertEquals("Đã rút", submitted.getStatus());
        assertFalse(ApplicationRepository.withdrawApplication(submitted));
        assertFalse(ApplicationRepository.canReviewApplication(submitted.getApplicationId()));

        assertTrue(new Application("Java", "JobMap", "01/01", "Đang xử lý").canWithdraw());
        Application interview = new Application("Java", "JobMap", "01/01", "Phỏng vấn");
        ApplicationRepository.addApplication(interview);
        assertFalse(ApplicationRepository.withdrawApplication(interview));
        assertTrue(ApplicationRepository.canReviewApplication(interview.getApplicationId()));
        assertFalse(ApplicationRepository.canReviewApplication(-1));
    }

    @Test
    public void reviewRepositoryRejectsInvalidAndDuplicateReviews() {
        Application application = new Application("Android", "JobMap", "01/01", "Phỏng vấn");
        long id = application.getApplicationId();

        assertFalse(ReviewRepository.addReview(new Review(0, 5, "Hợp lệ", "01/01")));
        assertFalse(ReviewRepository.addReview(new Review(id, 0, "Hợp lệ", "01/01")));
        assertFalse(ReviewRepository.addReview(new Review(id, 6, "Hợp lệ", "01/01")));
        assertFalse(ReviewRepository.addReview(new Review(id, 5, null, "01/01")));
        assertFalse(ReviewRepository.addReview(new Review(id, 5, "  ", "01/01")));
        assertTrue(ReviewRepository.addReview(new Review(id, 5, "Hợp lệ", "01/01")));
        assertTrue(ReviewRepository.hasReviewed(id));
        assertFalse(ReviewRepository.addReview(new Review(id, 4, "Đánh giá lại", "02/01")));
    }

    @Test
    public void matchingNormalizesSkillsAndDistinguishesUnknownFromEmptyRequirements() {
        // Java lặp chỉ được tính một lần và kỹ năng SQL vẫn chiếm nửa điểm.
        List<String> candidate = Arrays.asList(" JAVA ", "Java", null, " ");
        List<String> requirements = Arrays.asList("Java", " java ", "SQL", null, " ");
        assertEquals(30, MatchingEngine.calculateMatchScore(candidate, 0, job(requirements, 1, 21)));
        assertEquals(0, MatchingEngine.calculateMatchScore(null, 0, job(requirements, 1, 21)));
        assertEquals(0, MatchingEngine.calculateMatchScore(candidate, 0, job(null, 1, 21)));
        assertEquals(0, MatchingEngine.calculateMatchScore(candidate, 0, job(Arrays.asList(null, " "), 1, 21)));
        assertEquals(60, MatchingEngine.calculateMatchScore(null, 0, job(Collections.emptyList(), 1, 21)));
    }

    @Test
    public void matchingKeepsWeightsAndHandlesInvalidNumbers() {
        List<String> skills = Collections.singletonList("Java");
        assertEquals(0, MatchingEngine.calculateMatchScore(skills, 1, null));
        assertEquals(100, MatchingEngine.calculateMatchScore(skills, 1, job(skills, 1, 5)));
        assertEquals(83, MatchingEngine.calculateMatchScore(skills, 1, job(skills, 2, 10)));
        assertEquals(90, MatchingEngine.calculateMatchScore(skills, 1, job(skills, 1, 20)));
        assertEquals(85, MatchingEngine.calculateMatchScore(skills, 1, job(skills, 0, 21)));
        assertEquals(60, MatchingEngine.calculateMatchScore(skills, -1, job(skills, 1, -1)));
        assertEquals(60, MatchingEngine.calculateMatchScore(skills, 1, job(skills, -1, Double.NaN)));
        assertEquals(85, MatchingEngine.calculateMatchScore(skills, 1, job(skills, 0, Double.POSITIVE_INFINITY)));
    }

    @Test
    public void recommendationsKeepDemoScoresInDescendingOrder() {
        List<RecommendedJob> jobs = RecommendRepository.getRecommendedJobs();
        int[] expectedScores = {100, 75, 70, 63, 35};
        assertEquals(expectedScores.length, jobs.size());
        for (int i = 0; i < expectedScores.length; i++) {
            assertEquals(expectedScores[i], jobs.get(i).getMatchScore());
        }
    }

    private RecommendedJob job(List<String> skills, int requiredExperience, double distance) {
        return new RecommendedJob("Android", "JobMap", skills, requiredExperience, distance);
    }
}
