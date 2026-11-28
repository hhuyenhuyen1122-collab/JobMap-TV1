package com.jobmap.employer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;

import com.jobmap.core.model.Job;

/** Các thao tác dùng chung trên tin tuyển dụng (mở chi tiết, sửa, đóng/mở, xóa). */
public final class JobActions {
    private JobActions() {}

    public static void openDetail(Context c, long jobId) {
        Intent i = new Intent(c, JobDetailActivity.class);
        i.putExtra(JobDetailActivity.EXTRA_JOB_ID, jobId);
        c.startActivity(i);
    }

    public static void openApplicants(Context c, long jobId) {
        Intent i = new Intent(c, ApplicantListActivity.class);
        i.putExtra(ApplicantListActivity.EXTRA_JOB_ID, jobId);
        c.startActivity(i);
    }

    public static void create(Context c) {
        c.startActivity(new Intent(c, JobFormActivity.class));
    }

    public static void edit(Context c, long jobId) {
        Intent i = new Intent(c, JobFormActivity.class);
        i.putExtra(JobFormActivity.EXTRA_JOB_ID, jobId);
        c.startActivity(i);
    }

    /** Tin đang mở -> hỏi rồi đóng; tin nháp/đã đóng -> đăng/mở lại ngay. */
    public static void toggleOpen(final Activity act, final Job job, final Runnable done) {
        final EmployerRepository repo = EmployerRepository.get(act);
        if (Job.OPEN.equals(job.status)) {
            new AlertDialog.Builder(act)
                    .setTitle("Đóng tin tuyển dụng?")
                    .setMessage("Tin \"" + job.title + "\" sẽ không còn nhận hồ sơ mới. Bạn có thể mở lại sau.")
                    .setPositiveButton("Đóng tin", (d, w) -> {
                        repo.updateJobStatus(job.id, Job.CLOSED);
                        EmpUi.toast(act, "Đã đóng tin");
                        if (done != null) done.run();
                    })
                    .setNegativeButton("Hủy", (d, w) -> {
                        if (done != null) done.run();   // để giao diện (công tắc) trở về đúng trạng thái
                    })
                    .setOnCancelListener(d -> {
                        if (done != null) done.run();
                    })
                    .show();
        } else {
            repo.updateJobStatus(job.id, Job.OPEN);
            EmpUi.toast(act, Job.DRAFT.equals(job.status) ? "Đã đăng tin" : "Đã mở lại tin");
            if (done != null) done.run();
        }
    }

    public static void confirmDelete(final Activity act, final Job job, final Runnable done) {
        new AlertDialog.Builder(act)
                .setTitle("Xóa tin tuyển dụng?")
                .setMessage("Tin \"" + job.title + "\" và toàn bộ " + job.applicantCount
                        + " hồ sơ ứng tuyển sẽ bị xóa vĩnh viễn.")
                .setPositiveButton("Xóa", (d, w) -> {
                    EmployerRepository.get(act).deleteJob(job.id);
                    EmpUi.toast(act, "Đã xóa tin");
                    if (done != null) done.run();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
