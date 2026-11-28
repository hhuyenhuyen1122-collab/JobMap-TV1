package com.jobmap.core.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.jobmap.core.model.Job;
import com.jobmap.employer.EmployerSchema;

import java.util.ArrayList;
import java.util.List;

/**
 * CSDL SQLite dùng chung của app (file jobmap.db) - TV3 viết, cả nhóm dùng.
 *
 * Mỗi module có phần bảng riêng, thêm bảng của mình bằng cách:
 *   1) viết lớp XxxSchema trong package module (hàm create(db) và drop(db)),
 *   2) thêm một dòng gọi vào onCreate / onUpgrade bên dưới và tăng DB_VERSION.
 *
 * Hiện có: bảng yêu thích (favorites, TV2) và bộ nhớ đệm nhà tuyển dụng (EmployerSchema, TV3).
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "jobmap.db";
    public static final int DB_VERSION = 1;

    public static final String T_FAVORITE = "favorites";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) instance = new DatabaseHelper(context.getApplicationContext());
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_FAVORITE + " (job_id INTEGER PRIMARY KEY, title TEXT, company_name TEXT, "
                + "job_type TEXT, address TEXT, latitude REAL, longitude REAL, salary_min INTEGER, "
                + "salary_max INTEGER, negotiable INTEGER, saved_at INTEGER)");
        EmployerSchema.create(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + T_FAVORITE);
        EmployerSchema.drop(db);
        onCreate(db);
    }

    // ================================================================== Việc yêu thích (TV2 dùng)
    public boolean isFavorite(long jobId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM " + T_FAVORITE + " WHERE job_id = ?",
                new String[]{String.valueOf(jobId)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public void addFavorite(Job j) {
        ContentValues v = new ContentValues();
        v.put("job_id", j.id);
        v.put("title", j.title);
        v.put("company_name", j.companyName);
        v.put("job_type", j.jobType);
        v.put("address", j.address);
        v.put("latitude", j.latitude);
        v.put("longitude", j.longitude);
        v.put("salary_min", j.salaryMin);
        v.put("salary_max", j.salaryMax);
        v.put("negotiable", j.negotiable ? 1 : 0);
        v.put("saved_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict(T_FAVORITE, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void removeFavorite(long jobId) {
        getWritableDatabase().delete(T_FAVORITE, "job_id = ?", new String[]{String.valueOf(jobId)});
    }

    /** Danh sách việc đã lưu, mới lưu nằm trên cùng. */
    public List<Job> getFavorites() {
        List<Job> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM " + T_FAVORITE + " ORDER BY saved_at DESC", null);
        try {
            while (c.moveToNext()) {
                Job j = new Job();
                j.id = c.getLong(c.getColumnIndexOrThrow("job_id"));
                j.title = c.getString(c.getColumnIndexOrThrow("title"));
                j.companyName = c.getString(c.getColumnIndexOrThrow("company_name"));
                j.jobType = c.getString(c.getColumnIndexOrThrow("job_type"));
                j.address = c.getString(c.getColumnIndexOrThrow("address"));
                j.latitude = c.getDouble(c.getColumnIndexOrThrow("latitude"));
                j.longitude = c.getDouble(c.getColumnIndexOrThrow("longitude"));
                j.salaryMin = c.getInt(c.getColumnIndexOrThrow("salary_min"));
                j.salaryMax = c.getInt(c.getColumnIndexOrThrow("salary_max"));
                j.negotiable = c.getInt(c.getColumnIndexOrThrow("negotiable")) == 1;
                list.add(j);
            }
        } finally {
            c.close();
        }
        return list;
    }
}
