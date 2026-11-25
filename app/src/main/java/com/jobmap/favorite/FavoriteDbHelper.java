package com.jobmap.favorite;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.jobmap.job.model.Job;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * SQLite trong ứng dụng theo ví dụ SQLiteOpenHelper của slide (bài Core topic 3 và 7A).
 * Hai bảng:
 *  - favorite_jobs: việc làm đã lưu (Thêm, Xem, Xóa)
 *  - search_history: lịch sử tìm kiếm (Thêm, Xem, Sửa thời gian, Xóa một, Xóa tất cả)
 */
public class FavoriteDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "jobmap_local.db";
    private static final int DB_VERSION = 1;

    private static final String CREATE_FAVORITES =
            "CREATE TABLE favorite_jobs ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "job_id INTEGER UNIQUE NOT NULL, "
                    + "title TEXT NOT NULL, "
                    + "company_name TEXT, "
                    + "salary_min REAL, "
                    + "salary_max REAL, "
                    + "job_type TEXT, "
                    + "address TEXT, "
                    + "lat REAL, "
                    + "lng REAL, "
                    + "deadline TEXT, "
                    + "tags TEXT, "
                    + "saved_at INTEGER)";

    private static final String CREATE_HISTORY =
            "CREATE TABLE search_history ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "keyword TEXT UNIQUE NOT NULL, "
                    + "searched_at INTEGER)";

    public FavoriteDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_FAVORITES);
        db.execSQL(CREATE_HISTORY);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS favorite_jobs");
        db.execSQL("DROP TABLE IF EXISTS search_history");
        onCreate(db);
    }

    // ---------------- Việc yêu thích ----------------

    /** Thêm việc vào danh sách đã lưu. Trả về false nếu đã lưu trước đó. */
    public boolean addFavorite(Job job) {
        if (isFavorite(job.getId())) return false;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("job_id", job.getId());
        values.put("title", job.getTitle());
        values.put("company_name", job.getCompanyName());
        values.put("salary_min", job.getSalaryMin());
        values.put("salary_max", job.getSalaryMax());
        values.put("job_type", job.getJobType());
        values.put("address", job.getAddress());
        values.put("lat", job.getLat());
        values.put("lng", job.getLng());
        values.put("deadline", job.getDeadline());
        values.put("tags", join(job.getTags()));
        values.put("saved_at", System.currentTimeMillis());
        return db.insert("favorite_jobs", null, values) != -1;
    }

    public void removeFavorite(long jobId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("favorite_jobs", "job_id = ?", new String[]{String.valueOf(jobId)});
    }

    public boolean isFavorite(long jobId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT 1 FROM favorite_jobs WHERE job_id = ?", new String[]{String.valueOf(jobId)});
        boolean found = c.moveToFirst();
        c.close();
        return found;
    }

    /** Bấm lần 1 lưu, bấm lần 2 bỏ lưu. Trả về true nếu sau khi bấm việc đang được lưu. */
    public boolean toggleFavorite(Job job) {
        if (isFavorite(job.getId())) {
            removeFavorite(job.getId());
            return false;
        }
        addFavorite(job);
        return true;
    }

    public Set<Long> getFavoriteIds() {
        Set<Long> ids = new HashSet<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT job_id FROM favorite_jobs", null);
        while (c.moveToNext()) ids.add(c.getLong(0));
        c.close();
        return ids;
    }

    public List<Job> getAllFavorites() {
        List<Job> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT job_id, title, company_name, salary_min, salary_max, job_type, "
                + "address, lat, lng, deadline, tags FROM favorite_jobs ORDER BY saved_at DESC", null);
        while (c.moveToNext()) {
            Job job = new Job();
            job.setId(c.getLong(0));
            job.setTitle(c.getString(1));
            job.setCompanyName(c.getString(2));
            job.setSalaryMin(c.getDouble(3));
            job.setSalaryMax(c.getDouble(4));
            job.setJobType(c.getString(5));
            job.setAddress(c.getString(6));
            job.setLat(c.getDouble(7));
            job.setLng(c.getDouble(8));
            job.setDeadline(c.getString(9));
            String tags = c.getString(10);
            if (tags != null && !tags.isEmpty()) {
                for (String t : tags.split(",")) job.tag(t);
            }
            list.add(job);
        }
        c.close();
        return list;
    }

    public int countFavorites() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM favorite_jobs", null);
        c.moveToFirst();
        int n = c.getInt(0);
        c.close();
        return n;
    }

    // ---------------- Lịch sử tìm kiếm ----------------

    /** Lưu từ khóa; nếu đã có thì cập nhật thời gian để đưa lên đầu. */
    public void saveSearch(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("keyword", keyword.trim());
        values.put("searched_at", System.currentTimeMillis());
        int updated = db.update("search_history", values, "keyword = ?", new String[]{keyword.trim()});
        if (updated == 0) db.insert("search_history", null, values);
    }

    public List<String> getRecentSearches(int limit) {
        List<String> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT keyword FROM search_history ORDER BY searched_at DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
        while (c.moveToNext()) list.add(c.getString(0));
        c.close();
        return list;
    }

    public void deleteSearch(String keyword) {
        getWritableDatabase().delete("search_history", "keyword = ?", new String[]{keyword});
    }

    public void clearSearchHistory() {
        getWritableDatabase().delete("search_history", null, null);
    }

    private static String join(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String v : values) {
            if (sb.length() > 0) sb.append(',');
            sb.append(v);
        }
        return sb.toString();
    }
}
