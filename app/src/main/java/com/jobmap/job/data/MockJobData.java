package com.jobmap.job.data;

import com.jobmap.core.util.GeoUtils;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;
import com.jobmap.map.LocationHelper;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Dữ liệu mẫu đủ các trường hợp để test giao diện khi chưa có backend (ApiClient.USE_MOCK = true).
 *
 * Quy ước: mọi việc làm đặt theo độ lệch (km) so với vị trí mặc định Quận 1 (LocationHelper.DEFAULT_*),
 * nên khoảng cách luôn đúng nhóm khi app dùng vị trí mặc định (hoặc GPS giả lập ở Quận 1).
 *
 * Các trường hợp được phủ:
 *  - Khoảng cách: < 1 km, 1-3, 3-5, 5-10, > 10 km, > 15 km
 *  - Ngành: đủ 6 ngành trong bộ lọc
 *  - Kinh nghiệm: NONE, UNDER_1, 1_TO_3, 3_TO_5, MANAGER
 *  - Hình thức: FULL_TIME, PART_TIME, ONSITE, HYBRID, REMOTE
 *  - Lương: dưới 10, 10-15, 15-25, 25-40, trên 40, thỏa thuận
 *  - Điểm AI: có (matchPercent > 0) và không có (0)
 *  - Hạn nộp: đã hết hạn, hôm nay, sắp hết (1-3 ngày), còn lâu, không giới hạn (null)
 *  - Thời gian đăng: vừa xong, phút, giờ, ngày
 *  - Công ty không có đánh giá, không có tag, thiếu mô tả
 *  - Phân trang: hơn 40 việc (4 trang, mỗi trang 10)
 *  - Từ khóa không dấu: "ke toan" vẫn tìm ra "Kế toán"; từ khóa lạ trả về 0 kết quả (màn hình rỗng)
 *  - detail() với id không tồn tại trả về null (màn hình báo lỗi)
 */
public final class MockJobData {
    private static final String CNTT = "Công nghệ thông tin";
    private static final String MKT = "Marketing";
    private static final String UI = "Thiết kế UI/UX";
    private static final String KD = "Kinh doanh";
    private static final String KT = "Kế toán";
    private static final String NS = "Nhân sự";

    private static final List<Job> JOBS = new ArrayList<>();

    static {
        // id, tiêu đề, công ty, đánh giá, lương min, lương max, loại, hình thức, kinh nghiệm, ngành, địa chỉ,
        // dx (km sang đông), dy (km lên bắc), % AI, phút trước, ngày còn lại của hạn nộp (null = không hạn), tags...

        // ---- Dưới 1 km ----
        JOBS.add(make(3, "Senior Flutter/Android Dev", "VinID", 4.8, 25, 35, "FULL_TIME", "ONSITE", "3_TO_5", CNTT,
                "One Mount Group, Quận 1", 0.3, 0.2, 96, 120, 3, "Flutter", "Dart", "Android"));
        JOBS.add(make(2, "Senior Android Engineer (Kotlin)", "Viettel Solutions TP.HCM", 4.7, 25, 35, "FULL_TIME", "HYBRID", "3_TO_5", CNTT,
                "Bitexco, 285 Cách Mạng Tháng Tám, Quận 1", 0.5, -0.6, 94, 25, 12, "Hybrid", "Kotlin", "Jetpack Compose"));
        JOBS.add(make(12, "Tester/QA Engineer", "KMS Technology", 4.3, 12, 18, "FULL_TIME", "HYBRID", "1_TO_3", CNTT,
                "Quận 1, TP.HCM", 0.7, -0.3, 0, 90, 5, "Selenium", "API Test", "Hybrid"));
        JOBS.add(make(19, "Remote Backend Java Developer", "Remote Labs", 4.7, 28, 45, "FULL_TIME", "REMOTE", "3_TO_5", CNTT,
                "Làm việc từ xa (văn phòng đại diện Quận 1)", 0.1, 0.1, 91, 0, 16, "Java", "Spring Boot", "Remote"));
        JOBS.add(make(8, "Chuyên viên Content Marketing", "VCCorp", 4.2, 10, 15, "FULL_TIME", "HYBRID", "UNDER_1", MKT,
                "Phố Nguyễn Thị Minh Khai, Quận 1", -0.5, 0.4, 0, 60, 7, "Hybrid", "Content", "SEO"));
        JOBS.add(make(27, "Data Analyst (Fresher)", "Insight Data", 4.1, 12, 16, "FULL_TIME", "HYBRID", "NONE", CNTT,
                "Quận 1, TP.HCM", -0.3, -0.8, 90, 10, 12, "SQL", "Power BI", "Python"));

        // ---- 1 - 3 km ----
        JOBS.add(make(4, "Lập trình viên Android Kotlin", "Techcom Securities (TCBS)", 4.4, 20, 30, "FULL_TIME", "ONSITE", "1_TO_3", CNTT,
                "Bitexco, Quận 1", 1.5, 0.5, 92, 180, 1, "Kotlin", "MVVM", "Coroutines"));
        JOBS.add(make(7, "Mobile Flutter Developer", "VNPay Solutions", 4.3, 20, 32, "FULL_TIME", "HYBRID", "1_TO_3", CNTT,
                "Quận 1, TP.HCM", -1.8, 1.2, 85, 300, 9, "Flutter", "Dart", "REST API"));
        JOBS.add(make(9, "UI/UX Designer Junior", "Base.vn", 4.5, 15, 22, "FULL_TIME", "ONSITE", "UNDER_1", UI,
                "Quận 3, TP.HCM", -1.2, -1.0, 0, 720, 30, "Figma", "Prototype", "Design System"));
        JOBS.add(make(13, "Kế toán tổng hợp", "Công ty ABC", 4.0, 12, 18, "FULL_TIME", "ONSITE", "1_TO_3", KT,
                "Quận 3, TP.HCM", -2.0, 0.0, 0, 1000, 8, "MISA", "Thuế", "Báo cáo tài chính"));
        JOBS.add(make(14, "Sales Executive B2B", "Công ty XYZ", 3.9, 10, 20, "FULL_TIME", "ONSITE", "NONE", KD,
                "Quận 1, TP.HCM", 1.4, 0.9, 0, 45, 4, "B2B", "Tư vấn", "CRM"));
        JOBS.add(make(15, "Nhân viên hỗ trợ khách hàng (Part-time)", "Dịch vụ Sao Mai", 3.8, 6, 9, "PART_TIME", "ONSITE", "NONE", KD,
                "Quận 4, TP.HCM", 2.0, -1.5, 0, 30, 13, "Part-time", "Chăm sóc khách hàng"));
        JOBS.add(make(23, "Thực tập sinh Marketing Online", "Agency Sáng Tạo", 4.0, 3, 5, "PART_TIME", "ONSITE", "NONE", MKT,
                "Quận 1, TP.HCM", 1.0, 1.5, 0, 6000, -3, "SEO", "Facebook Ads"));      // đã hết hạn

        // ---- 3 - 5 km ----
        JOBS.add(make(6, "React Native / Mobile Engineer", "ZaloPay - VNG Corporation", 4.5, 22, 32, "FULL_TIME", "HYBRID", "1_TO_3", CNTT,
                "Quận 7, TP.HCM", 4.0, -2.0, 88, 2880, 20, "React Native", "Redux", "TypeScript"));
        JOBS.add(make(10, "Kỹ sư cầu nối BrSE (N2)", "CMC Global", 4.4, 40, 55, "FULL_TIME", "ONSITE", "3_TO_5", CNTT,
                "Quận Phú Nhuận, TP.HCM", -3.5, 2.5, 0, 4320, 14, "Tiếng Nhật N2", "Agile", "Jira"));
        JOBS.add(make(16, "Chuyên viên Tuyển dụng (HR)", "Nhân Lực Việt", 4.1, 12, 16, "FULL_TIME", "ONSITE", "UNDER_1", NS,
                "Quận Bình Thạnh, TP.HCM", 3.0, 2.0, 0, 500, 11, "Tuyển dụng", "Headhunt"));
        JOBS.add(make(21, "Chuyên viên Kế toán thuế", "Kiểm toán An Phát", 0, 0, 0, "FULL_TIME", "ONSITE", "3_TO_5", KT,
                "Quận 10, TP.HCM", -2.5, -2.0, 0, 100, null));                         // thỏa thuận, không hạn, không tag, thiếu mô tả
        JOBS.add(make(22, "Nhân viên kinh doanh bất động sản", "BĐS Nam Việt", 3.7, 0, 0, "FULL_TIME", "ONSITE", "NONE", KD,
                "Quận 4, TP.HCM", 3.5, -2.0, 0, 5, 0, "Hoa hồng", "Thị trường"));      // thỏa thuận, hạn hôm nay, vừa đăng
        JOBS.add(make(26, "DevOps Engineer", "Cloud Nine", 4.6, 30, 45, "FULL_TIME", "HYBRID", "3_TO_5", CNTT,
                "Quận 3, TP.HCM", 1.9, 2.2, 87, 400, 2, "Docker", "Kubernetes", "AWS"));

        // ---- 5 - 10 km ----
        JOBS.add(make(11, "AI Research Intern", "VinAI Research", 4.9, 10, 15, "PART_TIME", "ONSITE", "NONE", CNTT,
                "TechnoPark Tower, Bình Thạnh", 6.0, 3.0, 0, 200, 10, "Python", "PyTorch", "NLP"));
        JOBS.add(make(17, "Trưởng nhóm Marketing", "Brand House", 4.6, 35, 50, "FULL_TIME", "ONSITE", "MANAGER", MKT,
                "Quận 7, TP.HCM", -6.0, -4.0, 0, 2000, 18, "Brand", "Leadership", "Digital"));
        JOBS.add(make(18, "Giám đốc Kinh doanh khu vực", "Phân phối Đại Phát", 4.2, 50, 80, "FULL_TIME", "ONSITE", "MANAGER", KD,
                "Quận Gò Vấp, TP.HCM", 0.0, 8.0, 0, 7000, 25, "Quản lý", "B2B"));
        JOBS.add(make(20, "UI/UX Designer (Freelance)", "Freelance Studio", 4.0, 15, 20, "PART_TIME", "REMOTE", "1_TO_3", UI,
                "Làm việc từ xa", 5.0, 6.0, 0, 8000, 22, "Figma", "Remote"));
        JOBS.add(make(5, "Fresher Android Developer", "FPT Software", 4.6, 10, 15, "FULL_TIME", "ONSITE", "NONE", CNTT,
                "Khu Công Nghệ Cao, TP. Thủ Đức", 5.9, 8.0, 89, 1440, 15, "Java", "Kotlin", "OOP"));

        // ---- Trên 10 km ----
        JOBS.add(make(1, "Senior Frontend (React/Next)", "FPT Software", 4.6, 22, 32, "FULL_TIME", "HYBRID", "3_TO_5", CNTT,
                "F-Town Campus, Khu Công Nghệ Cao, TP. Thủ Đức", 10.0, 8.0, 98, 5, 6, "Hybrid", "ReactJS", "TypeScript"));
        JOBS.add(make(24, "Quản lý nhân sự (HR Manager)", "Tập đoàn Hòa Bình", 4.4, 30, 45, "FULL_TIME", "HYBRID", "MANAGER", NS,
                "Quận 12, TP.HCM", -9.0, -9.0, 0, 9000, 19, "Quản lý", "Chính sách nhân sự"));
        // Xa hơn 15 km: chỉ hiện khi chọn "Toàn thành phố"
        JOBS.add(make(25, "Lập trình viên PHP Laravel", "Web Xanh", 4.1, 14, 22, "FULL_TIME", "ONSITE", "UNDER_1", CNTT,
                "Thành phố Dĩ An, Bình Dương", 14.0, 11.0, 80, 1200, 21, "PHP", "Laravel", "MySQL"));

        // ---- Việc sinh tự động để đủ nhiều trang khi cuộn ----
        String[] industries = {CNTT, MKT, UI, KD, KT, NS};
        String[] exps = {"NONE", "UNDER_1", "1_TO_3", "3_TO_5", "MANAGER"};
        String[] works = {"ONSITE", "HYBRID", "REMOTE"};
        for (int i = 0; i < 18; i++) {
            String industry = industries[i % industries.length];
            double smin = 8 + (i * 3) % 25;
            double smax = smin + 5 + i % 7;
            if (i % 9 == 8) { smin = 0; smax = 0; }                      // thỉnh thoảng thỏa thuận
            JOBS.add(make(101 + i, "Vị trí mẫu " + (i + 1) + " - " + industry, "Công ty Mẫu " + (i + 1),
                    i % 5 == 4 ? 0 : 3.5 + (i % 15) / 10.0, smin, smax,
                    i % 4 == 0 ? "PART_TIME" : "FULL_TIME", works[i % works.length], exps[i % exps.length], industry,
                    "Địa chỉ mẫu " + (i + 1) + ", TP.HCM", ((i * 7) % 15) - 7, ((i * 5) % 13) - 6,
                    i % 3 == 0 ? 70 + i : 0, 30 + i * 173, i % 7 == 6 ? null : (Integer) (1 + (i * 3) % 25),
                    "Mẫu " + (i + 1)));
        }
    }

    private MockJobData() { }

    private static Job make(long id, String title, String company, double rating, double smin, double smax,
                            String type, String work, String exp, String industry, String address,
                            double dxKm, double dyKm, int match, int minutesAgo, Integer deadlineDays,
                            String... tags) {
        Job j = new Job();
        j.setId(id);
        j.setTitle(title);
        j.setCompanyName(company);
        j.setCompanyId(100 + id);
        j.setCompanyAddress(rating == 0 ? null : address);   // công ty không có đánh giá thì cũng thiếu địa chỉ trụ sở
        j.setCompanyRating(rating);
        j.setSalaryMin(smin);
        j.setSalaryMax(smax);
        j.setJobType(type);
        j.setWorkMode(work);
        j.setExperienceLevel(exp);
        j.setIndustry(industry);
        j.setAddress(address);
        j.setLat(LocationHelper.DEFAULT_LAT + dyKm / 110.57);
        j.setLng(LocationHelper.DEFAULT_LNG + dxKm / 109.4);
        j.setMatchPercent(match);
        j.setPostedAt(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                .format(new Date(System.currentTimeMillis() - minutesAgo * 60000L)));
        j.setDeadline(deadlineDays == null ? null : new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date(System.currentTimeMillis() + deadlineDays * 86400000L)));
        if (id != 21) {   // job 21 cố ý thiếu mô tả để test "Chưa có thông tin."
            j.setDescription("Tham gia phát triển và duy trì sản phẩm cho hàng triệu người dùng.\n"
                    + "Phối hợp với Product Owner và Designer để triển khai tính năng mới.\n"
                    + "Đề xuất cải tiến hiệu năng và chất lượng.");
            j.setRequirements("Tối thiểu " + experienceText(exp) + " kinh nghiệm ở vị trí tương đương.\n"
                    + "Thành thạo " + (tags.length > 0 ? tags[0] : "kỹ năng liên quan") + ".\n"
                    + "Có tư duy giải quyết vấn đề và làm việc nhóm tốt.");
            j.setBenefits("Thưởng tháng 13 và thưởng theo dự án.\nBảo hiểm sức khỏe cao cấp.\nMôi trường làm việc linh hoạt.");
        }
        for (String t : tags) j.tag(t);
        return j;
    }

    private static String experienceText(String code) {
        switch (code) {
            case "NONE": return "0";
            case "UNDER_1": return "6 tháng";
            case "1_TO_3": return "1 năm";
            case "MANAGER": return "5 năm (có quản lý nhóm)";
            default: return "3 năm";
        }
    }

    // ---------------- Công cụ nội bộ ----------------

    /** Bản sao đầy đủ của một Job, để không làm hỏng danh sách gốc khi gán khoảng cách. */
    private static Job copyOf(Job s) {
        Job c = new Job();
        c.setId(s.getId());
        c.setTitle(s.getTitle());
        c.setCompanyName(s.getCompanyName());
        c.setCompanyLogoUrl(s.getCompanyLogoUrl());
        c.setCompanyId(s.getCompanyId());
        c.setCompanyAddress(s.getCompanyAddress());
        c.setCompanyRating(s.getCompanyRating());
        c.setSalaryMin(s.getSalaryMin());
        c.setSalaryMax(s.getSalaryMax());
        c.setJobType(s.getJobType());
        c.setWorkMode(s.getWorkMode());
        c.setExperienceLevel(s.getExperienceLevel());
        c.setIndustry(s.getIndustry());
        c.setAddress(s.getAddress());
        c.setLat(s.getLat());
        c.setLng(s.getLng());
        c.setDistanceKm(s.getDistanceKm());
        c.setPostedAt(s.getPostedAt());
        c.setDeadline(s.getDeadline());
        c.setDescription(s.getDescription());
        c.setRequirements(s.getRequirements());
        c.setBenefits(s.getBenefits());
        c.setMatchPercent(s.getMatchPercent());
        c.setTags(new ArrayList<>(s.getTags()));
        return c;
    }

    /** Trả về bản sao của toàn bộ việc làm, đã gán khoảng cách tính từ vị trí (lat, lng). */
    private static List<Job> withDistance(double lat, double lng) {
        List<Job> list = new ArrayList<>();
        for (Job j : JOBS) {
            Job c = copyOf(j);
            c.setDistanceKm(Math.round(GeoUtils.distanceKm(lat, lng, j.getLat(), j.getLng()) * 10) / 10.0);
            list.add(c);
        }
        return list;
    }

    /** Chuẩn hóa chuỗi: bỏ khoảng trắng thừa, chữ thường, bỏ dấu tiếng Việt (đ -> d). */
    private static String norm(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s.trim().toLowerCase(Locale.getDefault()), Normalizer.Form.NFD);
        return t.replaceAll("\\p{M}", "").replace('đ', 'd');
    }

    private static boolean matches(Job j, JobFilter f) {
        // Từ khóa: tìm trong tên việc, công ty, ngành, địa chỉ và nhãn (không phân biệt dấu/hoa thường)
        String kw = norm(f.getKeyword());
        if (!kw.isEmpty()) {
            String hay = norm(j.getTitle() + " " + j.getCompanyName() + " " + j.getIndustry() + " "
                    + j.getAddress() + " " + j.getTags());
            if (!hay.contains(kw)) return false;
        }
        if (!f.getIndustries().isEmpty() && !f.getIndustries().contains(j.getIndustry())) return false;
        if (!f.getJobTypes().isEmpty() && !f.getJobTypes().contains(j.getJobType())) return false;
        if (!f.getWorkModes().isEmpty() && !f.getWorkModes().contains(j.getWorkMode())) return false;
        if (!f.getExperiences().isEmpty() && !f.getExperiences().contains(j.getExperienceLevel())) return false;
        if (f.getRadiusKm() > 0 && j.getDistanceKm() > f.getRadiusKm()) return false;
        if (!f.getArea().isEmpty() && !norm(j.getAddress()).contains(norm(f.getArea()))) return false;

        // Lương (triệu đồng/tháng)
        boolean negotiable = j.getSalaryMax() <= 0;
        if (JobFilter.SALARY_NEGOTIABLE.equals(f.getSalaryKey())) {
            return negotiable;                       // chỉ giữ việc lương thỏa thuận
        }
        if (!JobFilter.SALARY_ALL.equals(f.getSalaryKey())) {
            if (negotiable) return false;            // việc thỏa thuận không lọt vào các khoảng lương cụ thể
            Double min = f.getSalaryMin();
            Double max = f.getSalaryMax();
            if (min != null && j.getSalaryMax() < min) return false;
            if (max != null && j.getSalaryMin() >= max) return false;   // ">=" để "10-15" không lọt vào "dưới 10"
        }
        return true;
    }

    private static void sort(List<Job> list, String sortBy) {
        if (JobFilter.SORT_DISTANCE.equals(sortBy)) {
            Collections.sort(list, (a, b) -> Double.compare(a.getDistanceKm(), b.getDistanceKm()));
        } else if (JobFilter.SORT_SALARY.equals(sortBy)) {
            Collections.sort(list, (a, b) -> Double.compare(b.getSalaryMax(), a.getSalaryMax()));
        } else {
            Collections.sort(list, (a, b) -> b.getPostedAt().compareTo(a.getPostedAt()));
        }
    }

    private static PageResponse<Job> paginate(List<Job> all, int page, int size) {
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return new PageResponse<>(all.size(), page, size, new ArrayList<>(all.subList(from, to)));
    }

    // ---------------- API giả lập (JobRepository gọi) ----------------

    public static PageResponse<Job> search(JobFilter f, double lat, double lng, int page, int size) {
        List<Job> result = new ArrayList<>();
        for (Job j : withDistance(lat, lng)) {
            if (matches(j, f)) result.add(j);
        }
        sort(result, f.getSortBy());
        return paginate(result, page, size);
    }

    public static PageResponse<Job> nearby(double lat, double lng, double radiusKm, int page, int size) {
        List<Job> result = new ArrayList<>();
        for (Job j : withDistance(lat, lng)) {
            if (j.getDistanceKm() <= radiusKm) result.add(j);
        }
        sort(result, JobFilter.SORT_DISTANCE);
        return paginate(result, page, size);
    }

    /** Trả null nếu id không tồn tại (để test màn hình báo lỗi). */
    public static Job detail(long id, double lat, double lng) {
        for (Job j : withDistance(lat, lng)) {
            if (j.getId() == id) return j;
        }
        return null;
    }

    /** Gợi ý AI: các việc có matchPercent > 0, điểm cao trước. */
    public static List<Job> recommendations(double lat, double lng, int limit) {
        List<Job> list = new ArrayList<>();
        for (Job j : withDistance(lat, lng)) {
            if (j.getMatchPercent() > 0) list.add(j);
        }
        Collections.sort(list, (a, b) -> b.getMatchPercent() - a.getMatchPercent());
        return list.size() > limit ? new ArrayList<>(list.subList(0, limit)) : list;
    }
}