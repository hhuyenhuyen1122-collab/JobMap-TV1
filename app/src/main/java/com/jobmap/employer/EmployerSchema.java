package com.jobmap.employer;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

import com.jobmap.core.model.Applicant;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Job;

/** Bảng SQLite (bộ nhớ đệm) của module Employer, nằm trong DatabaseHelper dùng chung. */
public final class EmployerSchema {
    /** Đặt false khi nộp bài chính thức nếu không muốn có dữ liệu mẫu. */
    public static final boolean SEED_DEMO_DATA = true;

    public static final String T_COMPANY = "emp_companies";
    public static final String T_JOB = "emp_jobs";
    public static final String T_APPLICANT = "emp_applicants";

    private static final long DAY = 86400000L;
    private static final long HOUR = 3600000L;

    private EmployerSchema() {}

    public static void create(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_COMPANY + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, owner_id TEXT UNIQUE, name TEXT, short_name TEXT, "
                + "tax_code TEXT, industry TEXT, size TEXT, founded_year INTEGER, website TEXT, address TEXT, "
                + "latitude REAL, longitude REAL, description TEXT, benefits TEXT, logo_uri TEXT, cover_uri TEXT, "
                + "verified INTEGER)");
        db.execSQL("CREATE TABLE " + T_JOB + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, owner_id TEXT, code TEXT, title TEXT, category TEXT, "
                + "levels TEXT, job_type TEXT, salary_min INTEGER, salary_max INTEGER, negotiable INTEGER, "
                + "show_salary INTEGER, address TEXT, latitude REAL, longitude REAL, radius_km INTEGER, "
                + "description TEXT, requirements TEXT, benefits TEXT, quantity INTEGER, deadline INTEGER, "
                + "posted_at INTEGER, status TEXT, auto_close INTEGER, views INTEGER)");
        db.execSQL("CREATE TABLE " + T_APPLICANT + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, job_id INTEGER, name TEXT, title TEXT, email TEXT, "
                + "phone TEXT, address TEXT, education TEXT, experience_years REAL, expected_salary INTEGER, "
                + "skills TEXT, ai_score INTEGER, ai_strength TEXT, ai_concern TEXT, status TEXT, applied_at INTEGER, "
                + "interview_time TEXT, cv_uri TEXT, cv_name TEXT, summary TEXT)");
        db.execSQL("CREATE INDEX idx_emp_job_owner ON " + T_JOB + "(owner_id)");
        db.execSQL("CREATE INDEX idx_emp_app_job ON " + T_APPLICANT + "(job_id)");
        if (SEED_DEMO_DATA) seed(db);
    }

    public static void drop(SQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS " + T_APPLICANT);
        db.execSQL("DROP TABLE IF EXISTS " + T_JOB);
        db.execSQL("DROP TABLE IF EXISTS " + T_COMPANY);
    }

    // ------------------------------------------------------------------ dữ liệu mẫu
    private static void seed(SQLiteDatabase db) {
        String owner = SessionManager.DEMO_OWNER;

        ContentValues c = new ContentValues();
        c.put("owner_id", owner);
        c.put("name", "Công ty Cổ phần FPT Software");
        c.put("short_name", "FPT Software");
        c.put("tax_code", "0101601092");
        c.put("industry", "Công nghệ thông tin / Phần mềm");
        c.put("size", "1.000 - 2.500 nhân sự");
        c.put("founded_year", 1999);
        c.put("website", "https://fptsoftware.com");
        c.put("address", "Tòa nhà FPT, Phố Duy Tân, Cầu Giấy, Hà Nội");
        c.put("latitude", 21.0307);
        c.put("longitude", 105.7826);
        c.put("description", "Đơn vị tiên phong cung cấp giải pháp chuyển đổi số và gia công phần mềm cho "
                + "khách hàng toàn cầu. Môi trường Agile cởi mở, khuyến khích sáng tạo.");
        c.put("benefits", "Thưởng tháng 13 và KPI quý\nBảo hiểm sức khỏe cao cấp\nCấp MacBook Pro\nCơm trưa miễn phí");
        c.put("logo_uri", "");
        c.put("cover_uri", "");
        c.put("verified", 1);
        db.insert(T_COMPANY, null, c);

        long now = System.currentTimeMillis();
        long j1 = addJob(db, owner, "Senior React Native Developer", "Công nghệ thông tin / Phần mềm", "Senior",
                "Toàn thời gian", 25, 35, "Trung tâm R&D, Phố Duy Tân, Cầu Giấy, Hà Nội", 21.0307, 105.7826,
                2, 12, 1280, Job.OPEN, now - 20 * DAY);
        long j2 = addJob(db, owner, "Backend Java / Spring Boot", "Công nghệ thông tin / Phần mềm", "Middle,Senior",
                "Toàn thời gian", 18, 28, "Quận 1, TP. Hồ Chí Minh", 10.7769, 106.7009,
                3, 20, 840, Job.OPEN, now - 10 * DAY);
        addJob(db, owner, "UI/UX Product Designer", "Marketing / Truyền thông", "Junior,Middle",
                "Remote", 16, 22, "Quận 7, TP. Hồ Chí Minh", 10.7295, 106.7219,
                1, 25, 0, Job.DRAFT, now);

        addApplicant(db, j1, "Nguyễn Văn An", "Senior React Native Developer", "ĐH Bách Khoa Hà Nội", 3.5, 28,
                "React Native,TypeScript,Redux,CI/CD", 92,
                "3.5 năm thực chiến, thành thạo React Native, TypeScript và Redux Toolkit; từng phát hành 4 app lên Store.",
                "Tiếng Anh giao tiếp ở mức khá; chưa có kinh nghiệm quản lý nhóm trực tiếp.",
                Applicant.NEW, 1 * HOUR, "", "0982123419", "an.nguyen@example.com", "Cầu Giấy, Hà Nội");
        addApplicant(db, j1, "Lê Hoàng Long", "Backend Golang Developer", "ĐH FPT", 2, 24,
                "Golang,gRPC,Docker,PostgreSQL", 85,
                "Có kinh nghiệm xây dựng microservice và triển khai bằng Docker.",
                "Chưa làm việc nhiều với mobile.",
                Applicant.INTERVIEW, 30 * HOUR, "28/10/2026 14:00", "0912345678", "long.le@example.com", "Thanh Xuân, Hà Nội");
        addApplicant(db, j1, "Trần Thị Thu Thảo", "UI/UX Designer", "ĐH Mỹ thuật Công nghiệp", 3, 20,
                "Figma,Design System,User Research,Prototyping", 78,
                "3 năm thiết kế sản phẩm, có portfolio tốt.",
                "Cần làm rõ kinh nghiệm phối hợp với lập trình viên.",
                Applicant.APPROVED, 52 * HOUR, "", "0933456789", "thao.tran@example.com", "Đống Đa, Hà Nội");
        addApplicant(db, j2, "Phạm Quốc Bảo", "Java Backend Developer", "ĐH Khoa học Tự nhiên TP.HCM", 4, 26,
                "Java,Spring Boot,MySQL,JPA", 88,
                "4 năm làm Spring Boot, thiết kế REST API và tối ưu truy vấn MySQL.",
                "Chưa có kinh nghiệm với hệ thống tải lớn.",
                Applicant.NEW, 5 * HOUR, "", "0977111222", "bao.pham@example.com", "Quận 1, TP. Hồ Chí Minh");
        addApplicant(db, j2, "Võ Minh Khôi", "Fresher Java", "ĐH Công nghệ Thông tin", 0.5, 10,
                "Java,Android,SQL", 64,
                "Mới tốt nghiệp, có đồ án Android + Spring Boot.",
                "Còn thiếu kinh nghiệm thực tế.",
                Applicant.REJECTED, 80 * HOUR, "", "0966555444", "khoi.vo@example.com", "Thủ Đức, TP. Hồ Chí Minh");
    }

    private static long addJob(SQLiteDatabase db, String owner, String title, String category, String levels,
                        String type, int min, int max, String address, double lat, double lng,
                        int qty, int daysLeft, int views, String status, long postedAt) {
        ContentValues v = new ContentValues();
        v.put("owner_id", owner);
        v.put("code", "");
        v.put("title", title);
        v.put("category", category);
        v.put("levels", levels);
        v.put("job_type", type);
        v.put("salary_min", min);
        v.put("salary_max", max);
        v.put("negotiable", 0);
        v.put("show_salary", 1);
        v.put("address", address);
        v.put("latitude", lat);
        v.put("longitude", lng);
        v.put("radius_km", 5);
        v.put("description", "- Tham gia phát triển và tối ưu sản phẩm phục vụ người dùng Việt Nam.\n"
                + "- Phối hợp với đội ngũ Product và Backend để giao tính năng đúng hạn.");
        v.put("requirements", "- Tối thiểu 2 năm kinh nghiệm ở vị trí tương đương.\n- Có tinh thần học hỏi, làm việc nhóm tốt.");
        v.put("benefits", "- Thưởng tháng 13, thưởng hiệu suất.\n- Bảo hiểm sức khỏe, du lịch hằng năm.");
        v.put("quantity", qty);
        v.put("deadline", System.currentTimeMillis() + daysLeft * DAY);
        v.put("posted_at", postedAt);
        v.put("status", status);
        v.put("auto_close", 1);
        v.put("views", views);
        long id = db.insert(T_JOB, null, v);
        ContentValues code = new ContentValues();
        code.put("code", "TD-" + (1000 + id));
        db.update(T_JOB, code, "id = ?", new String[]{String.valueOf(id)});
        return id;
    }

    private static void addApplicant(SQLiteDatabase db, long jobId, String name, String title, String edu, double exp,
                              int salary, String skills, int ai, String strength, String concern, String status,
                              long agoMs, String interview, String phone, String email, String address) {
        ContentValues v = new ContentValues();
        v.put("job_id", jobId);
        v.put("name", name);
        v.put("title", title);
        v.put("email", email);
        v.put("phone", phone);
        v.put("address", address);
        v.put("education", edu);
        v.put("experience_years", exp);
        v.put("expected_salary", salary);
        v.put("skills", skills);
        v.put("ai_score", ai);
        v.put("ai_strength", strength);
        v.put("ai_concern", concern);
        v.put("status", status);
        v.put("applied_at", System.currentTimeMillis() - agoMs);
        v.put("interview_time", interview);
        v.put("cv_uri", "");   // module người tìm việc sẽ điền đường dẫn CV thật
        v.put("cv_name", "CV_" + name.replace(" ", "") + ".pdf");
        v.put("summary", strength);
        db.insert(T_APPLICANT, null, v);
    }
}
