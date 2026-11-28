
package com.jobmap.ai;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class MatchingEngine {

    // Tính tổng điểm phù hợp giữa ứng viên và công việc
    public static int calculateMatchScore(
            List<String> userSkills,
            int userExperience,
            RecommendedJob job) {

        if (job == null) {
            return 0;
        }

        // Tính điểm theo từng tiêu chí
        double skillScore = calculateSkillScore(
                userSkills, job.getRequiredSkills());

        double experienceScore = calculateExperienceScore(
                userExperience, job.getRequiredExperience());

        double distanceScore = calculateDistanceScore(
                job.getDistance());

        // Cộng điểm và làm tròn thành số nguyên
        int totalScore = (int) Math.round(
                skillScore + experienceScore + distanceScore);

        return Math.max(0, Math.min(100, totalScore));
    }

    // 1. Tính điểm kỹ năng (tối đa 60 điểm)
    private static double calculateSkillScore(
            List<String> userSkills,
            List<String> requiredSkills) {

        // Phân biệt dữ liệu bị thiếu với danh sách rỗng đã xác nhận không yêu cầu kỹ năng.
        if (requiredSkills == null) {
            return 0;
        }
        if (requiredSkills.isEmpty()) {
            return 60;
        }

        Set<String> required = uniqueSkills(requiredSkills);
        if (required.isEmpty()) {
            return 0;
        }

        Set<String> candidate = uniqueSkills(userSkills);
        int matchedSkills = 0;
        for (String skill : required) {
            if (candidate.contains(skill)) {
                matchedSkills++;
            }
        }
        return (double) matchedSkills / required.size() * 60;
    }

    // Loại kỹ năng trống và trùng, vẫn so sánh không phân biệt hoa thường.
    private static Set<String> uniqueSkills(List<String> skills) {
        Set<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (skills != null) {
            for (String skill : skills) {
                if (skill != null && !skill.trim().isEmpty()) {
                    unique.add(skill.trim());
                }
            }
        }
        return unique;
    }

    // 2. Tính điểm kinh nghiệm (tối đa 25 điểm)
    private static double calculateExperienceScore(
            int userExperience,
            int requiredExperience) {

        // Dữ liệu kinh nghiệm yêu cầu âm không đủ căn cứ để cho điểm.
        if (requiredExperience < 0) {
            return 0;
        }
        // Đủ kinh nghiệm hoặc không yêu cầu kinh nghiệm.
        if (requiredExperience == 0 || userExperience >= requiredExperience) {
            return 25;
        }

        // Chưa đủ kinh nghiệm thì tính theo tỷ lệ
        return (double) Math.max(0, userExperience)
                / requiredExperience * 25;
    }

    // 3. Tính điểm khoảng cách (tối đa 15 điểm)
    private static double calculateDistanceScore(double distance) {

        // Khoảng cách thiếu hoặc sai không được tính như một việc ở gần.
        if (!isValidDistance(distance)) {
            return 0;
        }
        if (distance <= 5) {
            return 15;
        } else if (distance <= 10) {
            return 10;
        } else if (distance <= 20) {
            return 5;
        } else {
            return 0;
        }
    }

    static boolean isValidDistance(double distance) {
        return Double.isFinite(distance) && distance >= 0;
    }
}
