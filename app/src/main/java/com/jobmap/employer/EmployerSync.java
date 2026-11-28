package com.jobmap.employer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.jobmap.core.api.ApiCallback;
import com.jobmap.core.api.ApiClient;
import com.jobmap.core.api.StatusRequest;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Company;
import com.jobmap.core.model.Job;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Call;

/**
 * Đồng bộ giữa SQLite (bộ nhớ đệm trong máy) và máy chủ Spring Boot.
 *  - pull: kéo công ty + tin + ứng viên của owner về, ghi đè bộ nhớ đệm.
 *  - push: mỗi thao tác ghi (đổi trạng thái, tạo/sửa/xóa tin, sửa công ty) được gửi lên server.
 * Mất mạng thì UI vẫn chạy bằng dữ liệu đệm; thao tác ghi lúc offline chưa được gửi lên server.
 */
public final class EmployerSync {
    private static final String TAG = "EmployerSync";
    private static final long MIN_INTERVAL_MS = 15000;

    private static final AtomicInteger pending = new AtomicInteger();   // số lệnh push đang chạy
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static volatile long lastPull = 0;
    private static boolean toldOffline = false;

    public interface Listener {
        void onSynced();
    }

    private EmployerSync() {}

    // ================================================================== PULL
    /** Kéo dữ liệu mới (tối đa 1 lần / 15 giây, bỏ qua nếu đang có lệnh push chưa xong). */
    public static void refresh(Context ctx, boolean force, final Listener listener) {
        if (!ApiClient.ENABLED || pending.get() > 0) return;
        long now = System.currentTimeMillis();
        if (!force && now - lastPull < MIN_INTERVAL_MS) return;
        lastPull = now;
        pull(ctx.getApplicationContext(), listener);
    }

    private static void pull(final Context app, final Listener listener) {
        final String owner = SessionManager.getOwnerId(app);
        final EmployerApi api = ApiClient.of(app, EmployerApi.class);
        final Object[] box = new Object[3];
        final int[] left = {3};
        final boolean[] failed = {false};

        final Runnable done = () -> {
            if (failed[0] || --left[0] > 0) return;
            @SuppressWarnings("unchecked")
            List<Job> jobs = (List<Job>) box[1];
            @SuppressWarnings("unchecked")
            List<Applicant> apps = (List<Applicant>) box[2];
            EmployerRepository.get(app).replaceCache(owner, (Company) box[0], jobs, apps);
            toldOffline = false;
            if (listener != null) listener.onSynced();
        };
        final ApiCallbackHelper fail = new ApiCallbackHelper(app, failed);

        api.getCompany(owner).enqueue(new ApiCallback<Company>() {
            @Override
            public void onSuccess(Company body) {
                box[0] = body;
                done.run();
            }

            @Override
            public void onError(String message) {
                fail.onError(message);
            }
        });
        api.getJobs(owner, null, null).enqueue(new ApiCallback<List<Job>>() {
            @Override
            public void onSuccess(List<Job> body) {
                box[1] = body;
                done.run();
            }

            @Override
            public void onError(String message) {
                fail.onError(message);
            }
        });
        api.getApplicants(owner, 0, null, null).enqueue(new ApiCallback<List<Applicant>>() {
            @Override
            public void onSuccess(List<Applicant> body) {
                box[2] = body;
                done.run();
            }

            @Override
            public void onError(String message) {
                fail.onError(message);
            }
        });
    }

    /** Gom xử lý khi một trong ba lệnh pull thất bại. */
    private static class ApiCallbackHelper {
        private final Context app;
        private final boolean[] failed;

        ApiCallbackHelper(Context app, boolean[] failed) {
            this.app = app;
            this.failed = failed;
        }

        void onError(String message) {
            if (failed[0]) return;
            failed[0] = true;
            lastPull = 0;   // lần sau thử lại ngay
            Log.w(TAG, "pull thất bại: " + message);
            if (!toldOffline) {
                toldOffline = true;
                Toast.makeText(app, "Chế độ ngoại tuyến: " + message, Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ================================================================== PUSH
    private static <T> void push(final Context app, Call<T> call, final ApiCallback<T> extra) {
        pending.incrementAndGet();
        call.enqueue(new ApiCallback<T>() {
            @Override
            public void onSuccess(T body) {
                pending.decrementAndGet();
                if (extra != null) extra.onSuccess(body);
            }

            @Override
            public void onError(String message) {
                pending.decrementAndGet();
                lastPull = 0;
                Log.w(TAG, "push thất bại: " + message);
                Toast.makeText(app, "Chưa đồng bộ lên máy chủ: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public static void pushApplicantStatus(Context ctx, long applicantId, String status, String interviewTime) {
        Context app = ctx.getApplicationContext();
        push(app, ApiClient.of(app, EmployerApi.class).updateApplicantStatus(applicantId, new StatusRequest(status, interviewTime)), null);
    }

    public static void pushJobCreate(Context ctx, final Job job) {
        final Context app = ctx.getApplicationContext();
        final long localId = job.id;
        push(app, ApiClient.of(app, EmployerApi.class).createJob(job), new ApiCallback<Job>() {
            @Override
            public void onSuccess(Job created) {
                try {   // thay id tạm trong máy bằng id thật của server
                    EmployerRepository.get(app).rekeyJob(localId, created.id, created.code);
                } catch (Exception e) {
                    Log.w(TAG, "rekey thất bại", e);
                    refresh(app, true, null);
                }
            }
        });
    }

    public static void pushJobUpdate(Context ctx, Job job) {
        Context app = ctx.getApplicationContext();
        push(app, ApiClient.of(app, EmployerApi.class).updateJob(job.id, job), null);
    }

    public static void pushJobStatus(Context ctx, long jobId, String status) {
        Context app = ctx.getApplicationContext();
        push(app, ApiClient.of(app, EmployerApi.class).updateJobStatus(jobId, new StatusRequest(status, null)), null);
    }

    public static void pushJobDelete(Context ctx, long jobId) {
        Context app = ctx.getApplicationContext();
        push(app, ApiClient.of(app, EmployerApi.class).deleteJob(jobId), null);
    }

    public static void pushCompany(Context ctx, Company c) {
        Context app = ctx.getApplicationContext();
        push(app, ApiClient.of(app, EmployerApi.class).updateCompany(c.ownerId, c), null);
    }
}
