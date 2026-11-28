package com.jobmap.server.seed;

import com.jobmap.server.model.Applicant;
import com.jobmap.server.model.Company;
import com.jobmap.server.model.Job;
import com.jobmap.server.repo.ApplicantRepository;
import com.jobmap.server.repo.CompanyRepository;
import com.jobmap.server.repo.JobRepository;
import com.jobmap.server.util.FileStore;
import com.jobmap.server.util.PdfFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.Date;

/** Nạp 50 việc mẫu (có tọa độ), 8 công ty và hồ sơ ứng viên mẫu (kèm CV PDF) khi bảng jobs còn trống. */
@Component
public class DataSeeder implements CommandLineRunner {
    private static final long DAY = 86400000L;
    private static final String IT = "Công nghệ thông tin / Phần mềm";
    private static final String MKT = "Marketing / Truyền thông";
    private static final String FIN = "Tài chính / Ngân hàng";
    private static final String EDU = "Giáo dục / Đào tạo";
    private static final String IND = "Sản xuất / Kỹ thuật";
    private static final String RET = "Bán lẻ / Dịch vụ";
    private static final String MED = "Y tế / Dược";

    // owner, tên ngắn, tên đầy đủ, MST
    private static final String[][] COMPANIES = {
            {"demo_employer", "FPT Software", "Công ty TNHH Phần mềm FPT", "0101601092"},
            {"emp_vng", "VNG", "Công ty Cổ phần VNG", "0303490096"},
            {"emp_viettel", "Viettel Solutions", "Tổng công ty Giải pháp Viettel", "0104093672"},
            {"emp_tiki", "Tiki", "Công ty Cổ phần Ti Ki", "0309532909"},
            {"emp_shopee", "Shopee Việt Nam", "Công ty TNHH Shopee", "0312120782"},
            {"emp_momo", "MoMo", "Công ty Cổ phần Dịch vụ Di động Trực tuyến", "0309891719"},
            {"emp_vingroup", "Vingroup", "Tập đoàn Vingroup", "0101245486"},
            {"emp_grab", "Grab Việt Nam", "Công ty TNHH Grab Việt Nam", "0312650163"}};

    // tên vị trí, ngành, cấp bậc, hình thức, lương từ, lương đến, kỹ năng
    private static final Object[][] TEMPLATES = {
            {"Android Developer", IT, "Junior,Middle", "Toàn thời gian", 15, 25, "Java,Android,SQLite,REST API"},
            {"Backend Java Spring Boot", IT, "Middle,Senior", "Toàn thời gian", 18, 30, "Java,Spring Boot,MySQL,JPA"},
            {"Frontend ReactJS", IT, "Junior,Middle", "Toàn thời gian", 14, 24, "React,TypeScript,Redux,CSS"},
            {"UI/UX Designer", MKT, "Junior,Middle", "Toàn thời gian", 12, 20, "Figma,Design System,Prototyping"},
            {"Nhân viên Marketing Online", MKT, "Fresher,Junior", "Toàn thời gian", 9, 15, "SEO,Facebook Ads,Content"},
            {"Kế toán tổng hợp", FIN, "Middle", "Toàn thời gian", 12, 18, "Kế toán,Excel,Thuế"},
            {"Giáo viên tiếng Anh", EDU, "Junior,Middle", "Bán thời gian", 10, 18, "IELTS,Giảng dạy,Giao tiếp"},
            {"Nhân viên bán hàng", RET, "Fresher", "Toàn thời gian", 7, 10, "Bán hàng,Giao tiếp,CSKH"},
            {"Kỹ sư cơ khí", IND, "Junior,Middle", "Toàn thời gian", 13, 22, "AutoCAD,SolidWorks,Bảo trì"},
            {"Thực tập sinh Data Analyst", IT, "Thực tập sinh", "Thực tập", 3, 5, "SQL,Python,Excel,Power BI"},
            {"Tester / QA", IT, "Fresher,Junior", "Toàn thời gian", 10, 16, "Test case,Selenium,Postman"},
            {"Nhân viên chăm sóc khách hàng", RET, "Fresher", "Remote", 8, 12, "CSKH,Giao tiếp,Tổng đài"},
            {"Dược sĩ", MED, "Junior", "Toàn thời gian", 10, 16, "Dược lâm sàng,Tư vấn,GPP"},
            {"DevOps Engineer", IT, "Senior", "Toàn thời gian", 30, 50, "Docker,Kubernetes,CI/CD,AWS"},
            {"Trưởng nhóm kinh doanh", RET, "Trưởng nhóm", "Toàn thời gian", 20, 35, "Quản lý,B2B,Đàm phán"}};

    // tên khu vực, thành phố, vĩ độ, kinh độ
    private static final Object[][] PLACES = {
            {"Quận 1", "TP. Hồ Chí Minh", 10.7769, 106.7009}, {"Quận 3", "TP. Hồ Chí Minh", 10.7843, 106.6844},
            {"Quận 7", "TP. Hồ Chí Minh", 10.7295, 106.7219}, {"Bình Thạnh", "TP. Hồ Chí Minh", 10.8106, 106.7091},
            {"Tân Bình", "TP. Hồ Chí Minh", 10.8015, 106.6527}, {"TP. Thủ Đức", "TP. Hồ Chí Minh", 10.8494, 106.7537},
            {"Gò Vấp", "TP. Hồ Chí Minh", 10.8386, 106.6652}, {"Quận 10", "TP. Hồ Chí Minh", 10.7727, 106.6679},
            {"Phú Nhuận", "TP. Hồ Chí Minh", 10.7992, 106.6803}, {"Quận 4", "TP. Hồ Chí Minh", 10.7578, 106.7013},
            {"Cầu Giấy", "Hà Nội", 21.0333, 105.7894}, {"Ba Đình", "Hà Nội", 21.0340, 105.8142},
            {"Hai Bà Trưng", "Hà Nội", 21.0066, 105.8570}, {"Nam Từ Liêm", "Hà Nội", 21.0122, 105.7650},
            {"Hải Châu", "Đà Nẵng", 16.0471, 108.2208}, {"Sơn Trà", "Đà Nẵng", 16.0746, 108.2403},
            {"Ninh Kiều", "Cần Thơ", 10.0341, 105.7873}};

    private static final String[] NAMES = {
            "Nguyễn Văn An", "Trần Thị Mai", "Lê Hoàng Long", "Phạm Quốc Bảo", "Võ Minh Khôi", "Đặng Thu Hà",
            "Bùi Anh Tuấn", "Hoàng Thị Lan", "Ngô Đức Huy", "Đỗ Khánh Linh", "Vũ Thành Nam", "Phan Thảo Nguyên",
            "Lý Gia Bảo", "Trương Mỹ Duyên", "Dương Quang Vinh", "Huỳnh Ngọc Trâm"};
    private static final String[] SCHOOLS = {
            "ĐH Bách Khoa TP.HCM", "ĐH Công nghệ Thông tin", "ĐH Khoa học Tự nhiên", "ĐH FPT", "ĐH Bách Khoa Hà Nội",
            "ĐH Kinh tế Quốc dân", "ĐH Sư phạm", "ĐH Ngoại thương"};

    private final JobRepository jobs;
    private final CompanyRepository companies;
    private final ApplicantRepository applicants;
    private final FileStore files;
    private final boolean enabled;

    public DataSeeder(JobRepository jobs, CompanyRepository companies, ApplicantRepository applicants,
                      FileStore files, @Value("${jobmap.seed:true}") boolean enabled) {
        this.jobs = jobs;
        this.companies = companies;
        this.applicants = applicants;
        this.files = files;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) throws Exception {
        if (!enabled || jobs.count() > 0) return;
        long now = System.currentTimeMillis();

        // ---- công ty (đặt ở Quận 1 / Cầu Giấy cho đơn giản)
        for (int i = 0; i < COMPANIES.length; i++) {
            Object[] place = PLACES[i % 2 == 0 ? 0 : 10];
            Company c = new Company();
            c.ownerId = COMPANIES[i][0];
            c.shortName = COMPANIES[i][1];
            c.name = COMPANIES[i][2];
            c.taxCode = COMPANIES[i][3];
            c.industry = IT;
            c.size = "1.000 - 2.500 nhân sự";
            c.foundedYear = 1999 + i * 2;
            c.website = "https://" + ascii(c.shortName).replace(" ", "").toLowerCase() + ".vn";
            c.address = "Tòa nhà văn phòng, " + place[0] + ", " + place[1];
            c.latitude = (double) place[2];
            c.longitude = (double) place[3];
            c.description = c.shortName + " là doanh nghiệp công nghệ hàng đầu, môi trường làm việc năng động, "
                    + "khuyến khích sáng tạo và phát triển nghề nghiệp lâu dài.";
            c.benefits = "Thưởng tháng 13 và KPI quý\nBảo hiểm sức khỏe cao cấp\nCấp laptop\nCơm trưa miễn phí";
            c.verified = true;
            companies.save(c);
        }

        // ---- 50 việc mẫu
        int appCounter = 0;
        for (int i = 0; i < 50; i++) {
            Object[] t = TEMPLATES[i % TEMPLATES.length];
            Object[] p = PLACES[(i * 7) % PLACES.length];
            String[] co = COMPANIES[i % COMPANIES.length];

            Job j = new Job();
            j.ownerId = co[0];
            j.title = (String) t[0];
            j.category = (String) t[1];
            j.levels = (String) t[2];
            j.jobType = (String) t[3];
            j.salaryMin = (int) t[4];
            j.salaryMax = (int) t[5];
            j.showSalary = true;
            j.address = "Số " + (10 + i * 3) + " đường số " + (1 + i % 20) + ", " + p[0] + ", " + p[1];
            // lệch nhẹ vài trăm mét để các ghim không trùng nhau trên bản đồ
            j.latitude = (double) p[2] + ((i * 37) % 100 - 50) / 10000.0;
            j.longitude = (double) p[3] + ((i * 53) % 100 - 50) / 10000.0;
            j.radiusKm = 5;
            j.description = "- Tham gia phát triển và vận hành sản phẩm tại " + co[1] + ".\n"
                    + "- Phối hợp với các bộ phận liên quan để hoàn thành mục tiêu quý.\n"
                    + "- Báo cáo tiến độ định kỳ cho quản lý trực tiếp.";
            j.requirements = "- Có kinh nghiệm phù hợp với cấp bậc " + t[2] + ".\n"
                    + "- Kỹ năng: " + t[6] + ".\n- Chủ động, làm việc nhóm tốt.";
            j.benefits = "- Thu nhập cạnh tranh, thưởng theo hiệu suất.\n- Bảo hiểm đầy đủ, du lịch hằng năm.";
            j.quantity = 1 + i % 4;
            j.deadline = now + (10 + i % 25) * DAY;
            j.postedAt = now - (i % 20) * DAY;
            j.views = 50 + (i * 53) % 1500;
            j.autoClose = true;
            j.status = i % 13 == 12 ? Job.CLOSED : (i % 11 == 10 ? Job.DRAFT : Job.OPEN);
            j = jobs.save(j);
            j.code = "TD-" + (1000 + j.id);
            jobs.save(j);

            // ---- hồ sơ ứng viên mẫu cho khoảng 2/3 số tin (có đủ 5 trạng thái)
            if (j.status.equals(Job.DRAFT) || i % 3 == 2) continue;
            int n = 1 + i % 4;
            for (int k = 0; k < n; k++) {
                String name = NAMES[(i * 3 + k * 5) % NAMES.length];
                Applicant a = new Applicant();
                a.jobId = j.id;
                a.ownerId = j.ownerId;
                a.name = name;
                a.title = j.title;
                a.email = ascii(name).replace(" ", ".").toLowerCase() + "@example.com";
                a.phone = String.format("09%08d", 10000000 + (appCounter * 7919) % 89999999);
                a.address = p[0] + ", " + p[1];
                a.education = SCHOOLS[(i + k) % SCHOOLS.length];
                a.experienceYears = ((i + k) % 9) * 0.5 + 0.5;
                a.expectedSalary = (int) t[4] + (k % 3) * 2;
                a.skills = (String) t[6];
                a.aiScore = 55 + (i * 17 + k * 29) % 45;
                a.aiStrength = "Kỹ năng khớp với yêu cầu: " + t[6] + ".";
                a.aiConcern = "Cần làm rõ kinh nghiệm làm việc nhóm và khả năng bắt đầu sớm.";
                a.summary = a.experienceYears + " năm kinh nghiệm ở vị trí tương đương.";
                a.status = Applicant.ALL[(i + k) % Applicant.ALL.length];
                a.appliedAt = now - ((i + k * 7) % 72 + 1) * 3600000L;
                if (Applicant.INTERVIEW.equals(a.status)) {
                    a.interviewTime = new SimpleDateFormat("dd/MM/yyyy HH:mm")
                            .format(new Date(now + (2 + k) * DAY));
                }
                a = applicants.save(a);

                String fileName = "CV_" + ascii(name).replace(" ", "") + ".pdf";
                byte[] pdf = PdfFactory.simple("CURRICULUM VITAE", "", "Ho ten: " + name,
                        "Vi tri ung tuyen: " + j.title, "Email: " + a.email, "Dien thoai: " + a.phone,
                        "Hoc van: " + a.education, "Kinh nghiem: " + a.experienceYears + " nam",
                        "Ky nang: " + t[6], "", "(CV mau do he thong JobMap tao)");
                a.cvFile = files.store(a.id, fileName, pdf);
                a.cvName = fileName;
                a.cvUri = "/api/applicants/" + a.id + "/cv";
                applicants.save(a);
                appCounter++;
            }
        }
        System.out.println("[JobMap] Đã nạp dữ liệu mẫu: " + jobs.count() + " việc, "
                + applicants.count() + " hồ sơ ứng viên.");
    }

    private static String ascii(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replace('đ', 'd').replace('Đ', 'D');
    }
}
