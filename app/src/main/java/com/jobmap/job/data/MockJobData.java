package com.jobmap.job.data;

import com.jobmap.core.util.GeoUtils;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Dữ liệu mẫu để làm giao diện khi backend chưa sẵn sàng (ApiClient.USE_MOCK = true).
 * Tọa độ nằm quanh Quận 1 và TP. Thủ Đức, TP.HCM.
 */
public final class MockJobData {
    private static final List<Job> JOBS = new ArrayList<>();

    static {
        JOBS.add(make(1, "Senior Frontend (React/Next)", "FPT Software", 22, 32, "FULL_TIME", "HYBRID", "3_TO_5",
                "Công nghệ thông tin", "F-Town Campus, Khu Công Nghệ Cao, TP. Thủ Đức", 10.8412, 106.8097, 98, 3,
                "Hybrid", "ReactJS", "TypeScript"));
        JOBS.add(make(2, "Senior Android Engineer (Kotlin)", "Viettel Solutions TP.HCM", 25, 35, "FULL_TIME", "HYBRID", "3_TO_5",
                "Công nghệ thông tin", "Tòa nhà Bitexco, 285 Cách Mạng Tháng Tám, Quận 1", 10.7716, 106.7044, 94, 25,
                "Hybrid", "Kotlin", "Jetpack Compose"));
        JOBS.add(make(3, "Senior Flutter/Android Dev", "VinID", 25, 35, "FULL_TIME", "ONSITE", "3_TO_5",
                "Công nghệ thông tin", "One Mount Group, Quận 1", 10.7790, 106.7000, 96, 120,
                "Flutter", "Dart", "Android"));
        JOBS.add(make(4, "Lập trình viên Android Kotlin", "Techcom Securities (TCBS)", 20, 30, "FULL_TIME", "ONSITE", "1_TO_3",
                "Công nghệ thông tin", "Bitexco, Quận 1", 10.7716, 106.7044, 92, 180,
                "Kotlin", "MVVM", "Coroutines"));
        JOBS.add(make(5, "Fresher Android Developer", "FPT Software", 10, 15, "FULL_TIME", "ONSITE", "NONE",
                "Công nghệ thông tin", "Khu CNC, TP. Thủ Đức", 10.8525, 106.7869, 89, 1440,
                "Java", "Kotlin", "OOP"));
        JOBS.add(make(6, "React Native / Mobile Engineer", "ZaloPay - VNG Corporation", 22, 32, "FULL_TIME", "HYBRID", "1_TO_3",
                "Công nghệ thông tin", "Khu Đô thị Sala, TP. Thủ Đức", 10.7414, 106.7343, 88, 2880,
                "React Native", "Redux", "TypeScript"));
        JOBS.add(make(7, "Mobile Flutter Developer", "VNPay Solutions", 20, 32, "FULL_TIME", "HYBRID", "1_TO_3",
                "Công nghệ thông tin", "Quận 1, TP.HCM", 10.7800, 106.6950, 85, 300,
                "Flutter", "Dart", "REST API"));
        JOBS.add(make(8, "Chuyên viên Content Marketing", "VCCorp", 10, 15, "FULL_TIME", "HYBRID", "UNDER_1",
                "Marketing", "Phố Nguyễn Thị Minh Khai, Quận 1", 10.7845, 106.7025, 0, 60,
                "Hybrid", "Content", "SEO"));
        JOBS.add(make(9, "UI/UX Designer Junior", "Base.vn", 15, 22, "FULL_TIME", "ONSITE", "UNDER_1",
                "Thiết kế UI/UX", "Quận 3, TP.HCM", 10.7700, 106.6900, 0, 720,
                "Figma", "Prototype", "Design System"));
        JOBS.add(make(10, "Kỹ sư Cầu nối BrSE (N2)", "CMC Global", 25, 40, "FULL_TIME", "ONSITE", "3_TO_5",
                "Công nghệ thông tin", "Quận 1, TP.HCM", 10.7880, 106.6850, 0, 4320,
                "Tiếng Nhật N2", "Agile", "Jira"));
        JOBS.add(make(11, "AI Research Intern", "VinAI Research", 10, 15, "PART_TIME", "ONSITE", "NONE",
                "Công nghệ thông tin", "TechnoPark Tower, TP. Thủ Đức", 10.8456, 106.8101, 0, 200,
                "Python", "PyTorch", "NLP"));
        JOBS.add(make(12, "Tester/QA Engineer", "KMS Technology", 12, 18, "FULL_TIME", "HYBRID", "1_TO_3",
                "Công nghệ thông tin", "Quận 1, TP.HCM", 10.7765, 106.7005, 0, 90,
                "Selenium", "API Test", "Hybrid"));
        JOBS.add(make(13, "Kế toán tổng hợp", "Công ty ABC", 12, 18, "FULL_TIME", "ONSITE", "1_TO_3",
                "Kế toán", "Quận 3, TP.HCM", 10.7850, 106.6830, 0, 1000,
                "MISA", "Thuế", "Báo cáo tài chính"));
        JOBS.add(make(14, "Sales Executive B2B", "Công ty XYZ", 10, 20, "FULL_TIME", "ONSITE", "NONE",
                "Kinh doanh", "Quận 1, TP.HCM", 10.7790, 106.7060, 0, 45,
                "B2B", "Tư vấn", "CRM"));
    }

    private MockJobData() { }

    private static Job make(long id, String title, String company, double smin, double smax, String type,
                            String work, String exp, String industry, String address, double lat, double lng,
                            int match, int minutesAgo, String... tags) {
        Job j = new Job();
        j.setId(id);
        j.setTitle(title);
        j.setCompanyName(company);
        j.setCompanyId(100 + id);
        j.setCompanyAddress(address);
        j.setCompanyRating(4.5 + (id % 5) / 10.0);
        j.setSalaryMin(smin);
        j.setSalaryMax(smax);
        j.setJobType(type);
        j.setWorkMode(work);
        j.setExperienceLevel(exp);
        j.setIndustry(industry);
        j.setAddress(address);
        j.setLat(lat);
        j.setLng(lng);
        j.setMatchPercent(match);
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        j.setPostedAt(f.format(new Date(System.currentTimeMillis() - minutesAgo * 60000L)));
        j.setDeadline(new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date(System.currentTimeMillis() + (5 + id) * 86400000L)));
        j.setDescription("Tham gia phát triển và duy trì sản phẩm cho hàng triệu người dùng.\n"
                + "Phối hợp với Product Owner và Designer để triển khai tính năng mới.\n"
                + "Đề xuất cải tiến hiệu năng và chất lượng mã nguồn.");
        j.setRequirements("Tối thiểu " + experienceText(exp) + " kinh nghiệm ở vị trí tương đương.\n"
                + "Thành thạo " + (tags.length > 0 ? tags[0] : "công nghệ liên quan") + ".\n"
                + "Có tư duy giải quyết vấn đề và làm việc nhóm tốt.");
        j.setBenefits("Thưởng tháng 13 và thưởng theo dự án.\nBảo hiểm sức khỏe cao cấp.\nMôi trường làm việc linh hoạt.");
        for (String t : tags) j.tag(t);
        return j;
    }

    private static String experienceText(String code) {
        switch (code) {
            case "NONE": return "0";
            case "UNDER_1": return "6 tháng";
            case "1_TO_3": return "1 năm";
            default: return "3 năm";
        }
    }

    /** Gán khoảng cách từ vị trí người dùng cho mọi việc (dữ liệu mẫu dùng chung một danh sách). */
    private static void applyDistance(double lat, double lng) {
        for (Job j : JOBS) j.setDistanceKm(Math.round(GeoUtils.distanceKm(lat, lng, j.getLat(), j.getLng()) * 10) / 10.0);
    }

    public static PageResponse<Job> search(JobFilter f, double lat, double lng, int page, int size) {
        applyDistance(lat, lng);
        List<Job> result = new ArrayList<>();
        for (Job j : JOBS) {
            if (matches(j, f)) result.add(j);
        }
        sort(result, f.getSortBy());
        return paginate(result, page, size);
    }

    /** Chuẩn hóa chuỗi: bỏ khoảng trắng thừa, chữ thường, bỏ dấu tiếng Việt (đ -> d). */
    private static String norm(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s.trim().toLowerCase(Locale.getDefault()), Normalizer.Form.NFD);
        return t.replaceAll("\\p{M}", "").replace('đ', 'd');
    }

    private static boolean matches(Job j, JobFilter f) {
        // Từ khóa: tìm trong tên việc, công ty, ngành và nhãn (không phân biệt dấu/hoa thường)
        String kw = norm(f.getKeyword());
        if (!kw.isEmpty()) {
            String hay = norm(j.getTitle() + " " + j.getCompanyName() + " "
                    + j.getIndustry() + " " + j.getTags());
            if (!hay.contains(kw)) return false;
        }
        if (!f.getIndustries().isEmpty() && !f.getIndustries().contains(j.getIndustry())) return false;
        if (!f.getJobTypes().isEmpty() && !f.getJobTypes().contains(j.getJobType())) return false;
        if (!f.getWorkModes().isEmpty() && !f.getWorkModes().contains(j.getWorkMode())) return false;
        if (!f.getExperiences().isEmpty() && !f.getExperiences().contains(j.getExperienceLevel())) return false;
        if (f.getRadiusKm() > 0 && j.getDistanceKm() > f.getRadiusKm()) return false;

        // Lương (đơn vị: triệu đồng/tháng)
        if (JobFilter.SALARY_NEGOTIABLE.equals(f.getSalaryKey())) {
            if (j.getSalaryMax() > 0) return false;   // chỉ giữ việc lương thỏa thuận
        } else {
            Double min = f.getSalaryMin();
            Double max = f.getSalaryMax();
            if (min != null && j.getSalaryMax() < min) return false;
            if (max != null && j.getSalaryMin() >= max) return false;  // >= để "10-15" không lọt vào "dưới 10"
        }
        return true;
    }

    private static void sort(List<Job> list, String sortBy) {
        if (JobFilter.SORT_DISTANCE.equals(sortBy)) {
            Collections.sort(list, new Comparator<Job>() {
                @Override public int compare(Job a, Job b) { return Double.compare(a.getDistanceKm(), b.getDistanceKm()); }
            });
        } else if (JobFilter.SORT_SALARY.equals(sortBy)) {
            Collections.sort(list, new Comparator<Job>() {
                @Override public int compare(Job a, Job b) { return Double.compare(b.getSalaryMax(), a.getSalaryMax()); }
            });
        } else {
            Collections.sort(list, new Comparator<Job>() {
                @Override public int compare(Job a, Job b) { return b.getPostedAt().compareTo(a.getPostedAt()); }
            });
        }
    }

    private static PageResponse<Job> paginate(List<Job> all, int page, int size) {
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return new PageResponse<>(all.size(), page, size, new ArrayList<>(all.subList(from, to)));
    }

    public static PageResponse<Job> nearby(double lat, double lng, double radiusKm, int page, int size) {
        applyDistance(lat, lng);
        List<Job> result = new ArrayList<>();
        for (Job j : JOBS) {
            if (j.getDistanceKm() <= radiusKm) result.add(j);
        }
        sort(result, JobFilter.SORT_DISTANCE);
        return paginate(result, page, size);
    }

    public static Job detail(long id, double lat, double lng) {
        applyDistance(lat, lng);
        for (Job j : JOBS) {
            if (j.getId() == id) return j;
        }
        return null;
    }

    /** Gợi ý AI mẫu: các việc có matchPercent > 0, điểm cao trước. */
    public static List<Job> recommendations(double lat, double lng, int limit) {
        applyDistance(lat, lng);
        List<Job> list = new ArrayList<>();
        for (Job j : JOBS) {
            if (j.getMatchPercent() > 0) list.add(j);
        }
        Collections.sort(list, new Comparator<Job>() {
            @Override public int compare(Job a, Job b) { return b.getMatchPercent() - a.getMatchPercent(); }
        });
        return list.size() > limit ? new ArrayList<>(list.subList(0, limit)) : list;
    }
}