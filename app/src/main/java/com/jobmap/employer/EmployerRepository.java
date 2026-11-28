package com.jobmap.employer;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.jobmap.core.api.ApiClient;
import com.jobmap.core.db.DatabaseHelper;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.model.Company;
import com.jobmap.core.model.Job;

import java.util.ArrayList;
import java.util.List;

/**
 * Cổng truy cập dữ liệu duy nhất của module Employer.
 * Nếu sau này đổi sang Retrofit + Spring Boot, chỉ cần sửa bên trong lớp này, UI không đổi.
 *
 * Các hàm module khác có thể gọi:
 *  - insertApplicant(...)        : người tìm việc nộp hồ sơ -> hiện ở danh sách ứng viên của nhà tuyển dụng
 *  - getJobs(...), getJob(...)   : lấy tin tuyển dụng để hiển thị trên bản đồ / danh sách người tìm việc
 *  - setStatusListener(...)      : nhận sự kiện đổi trạng thái ứng viên để đẩy thông báo lên Firebase Realtime DB
 */
public class EmployerRepository {

    /** Lắng nghe việc nhà tuyển dụng đổi trạng thái ứng viên (để module Thông báo dùng). */
    public interface StatusListener {
        void onApplicantStatusChanged(Applicant applicant, String oldStatus, String newStatus);
    }

    private static final long DAY = 86400000L;

    private static EmployerRepository instance;
    private static volatile StatusListener statusListener;

    private final DatabaseHelper helper;
    private final Context app;

    private EmployerRepository(Context context) {
        app = context.getApplicationContext();
        helper = DatabaseHelper.getInstance(context);
    }

    public static synchronized EmployerRepository get(Context context) {
        if (instance == null) instance = new EmployerRepository(context.getApplicationContext());
        return instance;
    }

    public static void setStatusListener(StatusListener l) {
        statusListener = l;
    }

    // ================================================================== COMPANY
    /** Lấy hồ sơ công ty của owner; nếu chưa có thì tạo một hồ sơ trống. */
    public Company getOrCreateCompany(String ownerId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        Cursor c = db.query(EmployerSchema.T_COMPANY, null, "owner_id = ?", new String[]{ownerId},
                null, null, null);
        try {
            if (c.moveToFirst()) return readCompany(c);
        } finally {
            c.close();
        }
        ContentValues v = new ContentValues();
        v.put("owner_id", ownerId);
        v.put("name", "");
        long id = db.insert(EmployerSchema.T_COMPANY, null, v);
        Company company = new Company();
        company.id = id;
        company.ownerId = ownerId;
        return company;
    }

    public int updateCompany(Company c) {
        ContentValues v = new ContentValues();
        v.put("name", c.name);
        v.put("short_name", c.shortName);
        v.put("tax_code", c.taxCode);
        v.put("industry", c.industry);
        v.put("size", c.size);
        v.put("founded_year", c.foundedYear);
        v.put("website", c.website);
        v.put("address", c.address);
        v.put("latitude", c.latitude);
        v.put("longitude", c.longitude);
        v.put("description", c.description);
        v.put("benefits", c.benefits);
        v.put("logo_uri", c.logoUri);
        v.put("cover_uri", c.coverUri);
        v.put("verified", c.verified ? 1 : 0);
        int n = helper.getWritableDatabase().update(EmployerSchema.T_COMPANY, v, "id = ?",
                new String[]{String.valueOf(c.id)});
        if (n > 0 && ApiClient.ENABLED) EmployerSync.pushCompany(app, c);
        return n;
    }

    // ================================================================== JOB (CRUD)
    /** CREATE: thêm tin mới, trả về id (hoặc -1 nếu lỗi). */
    public long insertJob(Job j) {
        SQLiteDatabase db = helper.getWritableDatabase();
        if (j.postedAt <= 0) j.postedAt = System.currentTimeMillis();
        long id = db.insert(EmployerSchema.T_JOB, null, jobValues(j));
        if (id > 0) {
            j.id = id;
            if (j.code == null || j.code.isEmpty()) {
                j.code = "TD-" + (1000 + id);
                ContentValues v = new ContentValues();
                v.put("code", j.code);
                db.update(EmployerSchema.T_JOB, v, "id = ?", new String[]{String.valueOf(id)});
            }
            if (ApiClient.ENABLED) EmployerSync.pushJobCreate(app, j);
        }
        return id;
    }

    /** UPDATE: sửa tin. */
    public int updateJob(Job j) {
        int n = helper.getWritableDatabase().update(EmployerSchema.T_JOB, jobValues(j), "id = ?",
                new String[]{String.valueOf(j.id)});
        if (n > 0 && ApiClient.ENABLED) EmployerSync.pushJobUpdate(app, j);
        return n;
    }

    /** DELETE: xóa tin cùng toàn bộ hồ sơ ứng tuyển của tin đó. */
    public int deleteJob(long jobId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        String[] arg = {String.valueOf(jobId)};
        int n;
        db.beginTransaction();
        try {
            db.delete(EmployerSchema.T_APPLICANT, "job_id = ?", arg);
            n = db.delete(EmployerSchema.T_JOB, "id = ?", arg);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        if (n > 0 && ApiClient.ENABLED) EmployerSync.pushJobDelete(app, jobId);
        return n;
    }

    /** Đóng tin / mở lại tin / đăng tin nháp. Khi mở lại mà đã quá hạn thì gia hạn thêm 30 ngày. */
    public boolean updateJobStatus(long jobId, String status) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        if (Job.OPEN.equals(status)) {
            Job j = getJob(jobId);
            long now = System.currentTimeMillis();
            if (j != null && j.deadline < now) v.put("deadline", now + 30 * DAY);
            if (j != null && j.postedAt <= 0) v.put("posted_at", now);
        }
        boolean ok = helper.getWritableDatabase().update(EmployerSchema.T_JOB, v, "id = ?",
                new String[]{String.valueOf(jobId)}) > 0;
        if (ok && ApiClient.ENABLED) EmployerSync.pushJobStatus(app, jobId, status);
        return ok;
    }

    /** Tự động đóng các tin đã quá hạn nộp hồ sơ (chỉ tin bật "tự động đóng"). */
    public void autoCloseExpired(String ownerId) {
        ContentValues v = new ContentValues();
        v.put("status", Job.CLOSED);
        helper.getWritableDatabase().update(EmployerSchema.T_JOB, v,
                "owner_id = ? AND status = 'OPEN' AND auto_close = 1 AND deadline > 0 AND deadline < ?",
                new String[]{ownerId, String.valueOf(System.currentTimeMillis())});
    }

    /** READ một tin. */
    public Job getJob(long jobId) {
        List<Job> l = queryJobs("j.id = ?", new String[]{String.valueOf(jobId)}, "j.id");
        return l.isEmpty() ? null : l.get(0);
    }

    /**
     * READ danh sách tin đã đăng của owner.
     * @param status  null = tất cả, hoặc Job.OPEN / Job.DRAFT / Job.CLOSED
     * @param keyword null/rỗng = không lọc; tìm theo chức danh hoặc mã tin
     */
    public List<Job> getJobs(String ownerId, String status, String keyword) {
        StringBuilder where = new StringBuilder("j.owner_id = ?");
        List<String> args = new ArrayList<>();
        args.add(ownerId);
        if (status != null) {
            where.append(" AND j.status = ?");
            args.add(status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (j.title LIKE ? OR j.code LIKE ?)");
            String k = "%" + keyword.trim() + "%";
            args.add(k);
            args.add(k);
        }
        return queryJobs(where.toString(), args.toArray(new String[0]), "j.posted_at DESC, j.id DESC");
    }

    public int countJobs(String ownerId, String status) {
        if (status == null) {
            return scalar("SELECT COUNT(*) FROM " + EmployerSchema.T_JOB + " WHERE owner_id = ?",
                    new String[]{ownerId});
        }
        return scalar("SELECT COUNT(*) FROM " + EmployerSchema.T_JOB + " WHERE owner_id = ? AND status = ?",
                new String[]{ownerId, status});
    }

    public int sumViews(String ownerId) {
        return scalar("SELECT COALESCE(SUM(views), 0) FROM " + EmployerSchema.T_JOB + " WHERE owner_id = ?",
                new String[]{ownerId});
    }

    /** Module người tìm việc gọi khi một ứng viên xem tin này. */
    public void increaseViews(long jobId) {
        helper.getWritableDatabase().execSQL("UPDATE " + EmployerSchema.T_JOB
                + " SET views = views + 1 WHERE id = ?", new Object[]{jobId});
    }

    // ================================================================== APPLICANT
    /** Người tìm việc nộp hồ sơ vào tin jobId. */
    public long insertApplicant(Applicant a) {
        if (a.appliedAt <= 0) a.appliedAt = System.currentTimeMillis();
        if (a.status == null || a.status.isEmpty()) a.status = Applicant.NEW;
        ContentValues v = applicantValues(a);
        long id = helper.getWritableDatabase().insert(EmployerSchema.T_APPLICANT, null, v);
        a.id = id;
        return id;
    }

    public Applicant getApplicant(long id) {
        List<Applicant> l = queryApplicants("a.id = ?", new String[]{String.valueOf(id)});
        return l.isEmpty() ? null : l.get(0);
    }

    /**
     * @param jobId   0 = tất cả tin của owner
     * @param status  null = tất cả trạng thái
     * @param keyword tìm theo tên / chức danh / kỹ năng
     */
    public List<Applicant> getApplicants(String ownerId, long jobId, String status, String keyword) {
        StringBuilder where = new StringBuilder("j.owner_id = ?");
        List<String> args = new ArrayList<>();
        args.add(ownerId);
        if (jobId > 0) {
            where.append(" AND a.job_id = ?");
            args.add(String.valueOf(jobId));
        }
        if (status != null) {
            where.append(" AND a.status = ?");
            args.add(status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (a.name LIKE ? OR a.title LIKE ? OR a.skills LIKE ?)");
            String k = "%" + keyword.trim() + "%";
            args.add(k);
            args.add(k);
            args.add(k);
        }
        return queryApplicants(where.toString(), args.toArray(new String[0]));
    }

    /** Đếm hồ sơ của owner theo trạng thái (null = tất cả). */
    public int countApplicants(String ownerId, String status) {
        String sql = "SELECT COUNT(*) FROM " + EmployerSchema.T_APPLICANT + " a JOIN "
                + EmployerSchema.T_JOB + " j ON a.job_id = j.id WHERE j.owner_id = ?";
        if (status == null) return scalar(sql, new String[]{ownerId});
        return scalar(sql + " AND a.status = ?", new String[]{ownerId, status});
    }

    /** Đếm hồ sơ của một tin theo trạng thái (null = tất cả). */
    public int countApplicantsForJob(long jobId, String status) {
        String sql = "SELECT COUNT(*) FROM " + EmployerSchema.T_APPLICANT + " WHERE job_id = ?";
        if (status == null) return scalar(sql, new String[]{String.valueOf(jobId)});
        return scalar(sql + " AND status = ?", new String[]{String.valueOf(jobId), status});
    }

    /**
     * Cập nhật trạng thái tuyển dụng của ứng viên.
     * @param interviewTime null = giữ nguyên; chuỗi bất kỳ = ghi đè (dùng khi hẹn phỏng vấn)
     * Khi đổi sang "Đã tuyển" mà đủ số lượng và tin bật "tự động đóng" thì tin sẽ tự đóng.
     */
    public boolean updateApplicantStatus(long applicantId, String newStatus, String interviewTime) {
        Applicant before = getApplicant(applicantId);
        if (before == null) return false;
        ContentValues v = new ContentValues();
        v.put("status", newStatus);
        if (interviewTime != null) v.put("interview_time", interviewTime);
        int n = helper.getWritableDatabase().update(EmployerSchema.T_APPLICANT, v, "id = ?",
                new String[]{String.valueOf(applicantId)});
        if (n <= 0) return false;
        if (ApiClient.ENABLED) EmployerSync.pushApplicantStatus(app, applicantId, newStatus, interviewTime);

        if (Applicant.HIRED.equals(newStatus)) autoCloseIfFull(before.jobId);

        StatusListener l = statusListener;
        if (l != null) l.onApplicantStatusChanged(getApplicant(applicantId), before.status, newStatus);
        return true;
    }

    private void autoCloseIfFull(long jobId) {
        Job j = getJob(jobId);
        if (j == null || !j.autoClose || !Job.OPEN.equals(j.status)) return;
        if (countApplicantsForJob(jobId, Applicant.HIRED) >= j.quantity) updateJobStatus(jobId, Job.CLOSED);
    }

    // ================================================================== đồng bộ với server
    /** Ghi đè bộ nhớ đệm của owner bằng dữ liệu từ server (giữ nguyên id của server). Không đẩy ngược lên server. */
    public void replaceCache(String ownerId, Company company, List<Job> jobs, List<Applicant> applicants) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("DELETE FROM " + EmployerSchema.T_APPLICANT + " WHERE job_id IN (SELECT id FROM "
                    + EmployerSchema.T_JOB + " WHERE owner_id = ?)", new Object[]{ownerId});
            db.delete(EmployerSchema.T_JOB, "owner_id = ?", new String[]{ownerId});

            if (company != null) {
                company.ownerId = ownerId;
                ContentValues cv = new ContentValues();
                cv.put("name", company.name);
                cv.put("short_name", company.shortName);
                cv.put("tax_code", company.taxCode);
                cv.put("industry", company.industry);
                cv.put("size", company.size);
                cv.put("founded_year", company.foundedYear);
                cv.put("website", company.website);
                cv.put("address", company.address);
                cv.put("latitude", company.latitude);
                cv.put("longitude", company.longitude);
                cv.put("description", company.description);
                cv.put("benefits", company.benefits);
                cv.put("logo_uri", company.logoUri);
                cv.put("cover_uri", company.coverUri);
                cv.put("verified", company.verified ? 1 : 0);
                int rows = db.update(EmployerSchema.T_COMPANY, cv, "owner_id = ?", new String[]{ownerId});
                if (rows == 0) {
                    cv.put("owner_id", ownerId);
                    db.insert(EmployerSchema.T_COMPANY, null, cv);
                }
            }
            if (jobs != null) {
                for (Job j : jobs) {
                    ContentValues v = jobValues(j);
                    v.put("id", j.id);
                    v.put("owner_id", ownerId);
                    db.insertWithOnConflict(EmployerSchema.T_JOB, null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            if (applicants != null) {
                for (Applicant a : applicants) {
                    ContentValues v = applicantValues(a);
                    v.put("id", a.id);
                    v.put("cv_uri", ApiClient.absoluteUrl(app, a.cvUri));   // /api/... -> http://host:8080/api/...
                    db.insertWithOnConflict(EmployerSchema.T_APPLICANT, null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Sau khi server tạo tin: đổi id tạm trong máy thành id thật. */
    public void rekeyJob(long localId, long serverId, String code) {
        if (localId == serverId) return;
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("id", serverId);
            if (code != null && !code.isEmpty()) v.put("code", code);
            db.update(EmployerSchema.T_JOB, v, "id = ?", new String[]{String.valueOf(localId)});
            ContentValues a = new ContentValues();
            a.put("job_id", serverId);
            db.update(EmployerSchema.T_APPLICANT, a, "job_id = ?", new String[]{String.valueOf(localId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ================================================================== nội bộ
    private static final String JOB_SELECT =
            "SELECT j.*, "
                    + "(SELECT COUNT(*) FROM emp_applicants a WHERE a.job_id = j.id) AS app_count, "
                    + "(SELECT COUNT(*) FROM emp_applicants a WHERE a.job_id = j.id AND a.status = 'NEW') AS new_count "
                    + "FROM emp_jobs j";

    private List<Job> queryJobs(String where, String[] args, String orderBy) {
        List<Job> list = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                JOB_SELECT + " WHERE " + where + " ORDER BY " + orderBy, args);
        try {
            while (c.moveToNext()) list.add(readJob(c));
        } finally {
            c.close();
        }
        return list;
    }

    private List<Applicant> queryApplicants(String where, String[] args) {
        List<Applicant> list = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT a.*, j.title AS job_title FROM emp_applicants a LEFT JOIN emp_jobs j ON a.job_id = j.id"
                        + " WHERE " + where + " ORDER BY a.applied_at DESC", args);
        try {
            while (c.moveToNext()) list.add(readApplicant(c));
        } finally {
            c.close();
        }
        return list;
    }

    private int scalar(String sql, String[] args) {
        Cursor c = helper.getReadableDatabase().rawQuery(sql, args);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private static ContentValues applicantValues(Applicant a) {
        ContentValues v = new ContentValues();
        v.put("job_id", a.jobId);
        v.put("name", a.name);
        v.put("title", a.title);
        v.put("email", a.email);
        v.put("phone", a.phone);
        v.put("address", a.address);
        v.put("education", a.education);
        v.put("experience_years", a.experienceYears);
        v.put("expected_salary", a.expectedSalary);
        v.put("skills", a.skills);
        v.put("ai_score", a.aiScore);
        v.put("ai_strength", a.aiStrength);
        v.put("ai_concern", a.aiConcern);
        v.put("status", a.status);
        v.put("applied_at", a.appliedAt);
        v.put("interview_time", a.interviewTime);
        v.put("cv_uri", a.cvUri);
        v.put("cv_name", a.cvName);
        v.put("summary", a.summary);
        return v;
    }

    private static ContentValues jobValues(Job j) {
        ContentValues v = new ContentValues();
        v.put("owner_id", j.ownerId);
        v.put("code", j.code);
        v.put("title", j.title);
        v.put("category", j.category);
        v.put("levels", j.levels);
        v.put("job_type", j.jobType);
        v.put("salary_min", j.salaryMin);
        v.put("salary_max", j.salaryMax);
        v.put("negotiable", j.negotiable ? 1 : 0);
        v.put("show_salary", j.showSalary ? 1 : 0);
        v.put("address", j.address);
        v.put("latitude", j.latitude);
        v.put("longitude", j.longitude);
        v.put("radius_km", j.radiusKm);
        v.put("description", j.description);
        v.put("requirements", j.requirements);
        v.put("benefits", j.benefits);
        v.put("quantity", j.quantity);
        v.put("deadline", j.deadline);
        v.put("posted_at", j.postedAt);
        v.put("status", j.status);
        v.put("auto_close", j.autoClose ? 1 : 0);
        v.put("views", j.views);
        return v;
    }

    private static String s(Cursor c, String col) {
        String v = c.getString(c.getColumnIndexOrThrow(col));
        return v == null ? "" : v;
    }

    private static int i(Cursor c, String col) {
        return c.getInt(c.getColumnIndexOrThrow(col));
    }

    private static long l(Cursor c, String col) {
        return c.getLong(c.getColumnIndexOrThrow(col));
    }

    private static double d(Cursor c, String col) {
        return c.getDouble(c.getColumnIndexOrThrow(col));
    }

    private static Company readCompany(Cursor c) {
        Company x = new Company();
        x.id = l(c, "id");
        x.ownerId = s(c, "owner_id");
        x.name = s(c, "name");
        x.shortName = s(c, "short_name");
        x.taxCode = s(c, "tax_code");
        x.industry = s(c, "industry");
        x.size = s(c, "size");
        x.foundedYear = i(c, "founded_year");
        x.website = s(c, "website");
        x.address = s(c, "address");
        x.latitude = d(c, "latitude");
        x.longitude = d(c, "longitude");
        x.description = s(c, "description");
        x.benefits = s(c, "benefits");
        x.logoUri = s(c, "logo_uri");
        x.coverUri = s(c, "cover_uri");
        x.verified = i(c, "verified") == 1;
        return x;
    }

    private static Job readJob(Cursor c) {
        Job j = new Job();
        j.id = l(c, "id");
        j.ownerId = s(c, "owner_id");
        j.code = s(c, "code");
        j.title = s(c, "title");
        j.category = s(c, "category");
        j.levels = s(c, "levels");
        j.jobType = s(c, "job_type");
        j.salaryMin = i(c, "salary_min");
        j.salaryMax = i(c, "salary_max");
        j.negotiable = i(c, "negotiable") == 1;
        j.showSalary = i(c, "show_salary") == 1;
        j.address = s(c, "address");
        j.latitude = d(c, "latitude");
        j.longitude = d(c, "longitude");
        j.radiusKm = i(c, "radius_km");
        j.description = s(c, "description");
        j.requirements = s(c, "requirements");
        j.benefits = s(c, "benefits");
        j.quantity = i(c, "quantity");
        j.deadline = l(c, "deadline");
        j.postedAt = l(c, "posted_at");
        j.status = s(c, "status");
        j.autoClose = i(c, "auto_close") == 1;
        j.views = i(c, "views");
        j.applicantCount = i(c, "app_count");
        j.newCount = i(c, "new_count");
        return j;
    }

    private static Applicant readApplicant(Cursor c) {
        Applicant a = new Applicant();
        a.id = l(c, "id");
        a.jobId = l(c, "job_id");
        a.name = s(c, "name");
        a.title = s(c, "title");
        a.email = s(c, "email");
        a.phone = s(c, "phone");
        a.address = s(c, "address");
        a.education = s(c, "education");
        a.experienceYears = d(c, "experience_years");
        a.expectedSalary = i(c, "expected_salary");
        a.skills = s(c, "skills");
        a.aiScore = i(c, "ai_score");
        a.aiStrength = s(c, "ai_strength");
        a.aiConcern = s(c, "ai_concern");
        a.status = s(c, "status");
        a.appliedAt = l(c, "applied_at");
        a.interviewTime = s(c, "interview_time");
        a.cvUri = s(c, "cv_uri");
        a.cvName = s(c, "cv_name");
        a.summary = s(c, "summary");
        a.jobTitle = s(c, "job_title");
        return a;
    }
}
