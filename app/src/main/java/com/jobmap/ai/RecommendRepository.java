
package com.jobmap.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RecommendRepository {

    // Lấy danh sách việc làm gợi ý
    public static List<RecommendedJob> getRecommendedJobs() {

        // Kỹ năng giả của ứng viên
        // Sau này lấy từ API hồ sơ của TV1
        List<String> userSkills = Arrays.asList(
                "Java", "SQL", "Android", "Git"
        );

        // Kinh nghiệm giả: 1 năm
        int userExperience = 1;

        // Danh sách công việc mẫu
        // Sau này lấy dữ liệu từ API
        List<RecommendedJob> jobs = new ArrayList<>();

        jobs.add(new RecommendedJob(
                "Android Developer Intern",
                "Công ty ABC",
                Arrays.asList("Java", "Android", "Git"),
                0,
                3.5
        ));

        jobs.add(new RecommendedJob(
                "Java Developer Intern",
                "Công ty XYZ",
                Arrays.asList("Java", "SQL", "Spring Boot"),
                1,
                6.0
        ));

        jobs.add(new RecommendedJob(
                "Nhân viên IT Support",
                "Công ty DEF",
                Arrays.asList("SQL", "Networking"),
                1,
                4.0
        ));

        jobs.add(new RecommendedJob(
                "Backend Developer",
                "Công ty FPT",
                Arrays.asList("Java", "SQL", "Git", "Spring Boot"),
                2,
                12.0
        ));

        jobs.add(new RecommendedJob(
                "Frontend Developer",
                "Công ty JobMap Demo",
                Arrays.asList("HTML", "CSS", "JavaScript"),
                1,
                8.0
        ));

        // Duyệt từng công việc để tính điểm phù hợp
        for (RecommendedJob job : jobs) {

            int score = MatchingEngine.calculateMatchScore(
                    userSkills,
                    userExperience,
                    job
            );

            // Lưu điểm vào đối tượng công việc
            job.setMatchScore(score);
        }

        // Sắp xếp điểm phù hợp từ cao xuống thấp
        jobs.sort((a, b) -> Integer.compare(
                b.getMatchScore(),
                a.getMatchScore()
        ));

        // Trả về danh sách đã tính điểm và sắp xếp
        return jobs;
    }
}
