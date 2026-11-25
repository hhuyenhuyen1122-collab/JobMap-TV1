package com.jobmap.job.ui;

import com.jobmap.job.model.JobFilter;

/** MainActivity cài đặt interface này để các Fragment chuyển tab mà không biết chi tiết về Activity. */
public interface HostNavigator {
    /** Chuyển sang tab "Tìm việc" với bộ lọc cho trước. */
    void showJobList(JobFilter filter);

    /** Chuyển sang tab "Bản đồ" với bộ lọc cho trước (có thể null). */
    void showMap(JobFilter filter);

    /** Chuyển sang tab "Đã lưu". */
    void showSaved();
}
