
package com.jobmap.job.data;

import android.os.Handler;
import android.os.Looper;

import com.jobmap.core.api.ApiClient;
import com.jobmap.job.api.JobApi;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Lớp trung gian giữa màn hình và nguồn dữ liệu (server qua Retrofit hoặc dữ liệu mẫu).
 * Retrofit.enqueue chạy ngầm và trả kết quả về main thread nên không cần tự viết thread.
 */
public class JobRepository {
    public static final int PAGE_SIZE = 10;
    private static final long MOCK_DELAY_MS = 400;

    // Bật dữ liệu mẫu trong giai đoạn kiểm tra giao diện.
    public static final boolean USE_MOCK = true;

    /** Callback đơn giản cho kết quả bất đồng bộ. */
    public interface Callback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private JobApi api;

    private JobApi api() {
        if (api == null) api = ApiClient.of(JobApi.class);
        return api;
    }

    public void search(JobFilter f, double lat, double lng, boolean hasLocation,
                       int page, Callback<PageResponse<Job>> cb) {
        search(f, lat, lng, hasLocation, page, PAGE_SIZE, cb);
    }

    /** Như search nhưng chọn số dòng mỗi trang (bản đồ cần nhiều việc cùng lúc). */
    public void search(final JobFilter f, final double lat, final double lng,
                       final boolean hasLocation, final int page, final int size,
                       final Callback<PageResponse<Job>> cb) {
        if (USE_MOCK) {
            mainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    cb.onSuccess(MockJobData.search(f, lat, lng, page, size));
                }
            }, MOCK_DELAY_MS);
            return;
        }

        String industry = join(f.getIndustries());
        String jobType = join(f.getJobTypes());
        String workMode = join(f.getWorkModes());
        String experience = join(f.getExperiences());
        Double radius = f.getRadiusKm() > 0 && hasLocation ? f.getRadiusKm() : null;

        enqueue(api().search(emptyToNull(f.getKeyword()), industry,
                f.getSalaryMin(), f.getSalaryMax(), jobType, workMode,
                experience, hasLocation ? lat : null, hasLocation ? lng : null,
                radius, f.getSortBy(), page, size), cb);
    }

    public void nearby(final double lat, final double lng, final double radiusKm,
                       final int page, final Callback<PageResponse<Job>> cb) {
        if (USE_MOCK) {
            mainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    cb.onSuccess(MockJobData.nearby(lat, lng, radiusKm, page, 50));
                }
            }, MOCK_DELAY_MS);
            return;
        }

        enqueue(api().nearby(lat, lng, radiusKm, page, 50), cb);
    }

    public void detail(final long id, final double lat, final double lng,
                       final Callback<Job> cb) {
        if (USE_MOCK) {
            mainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    Job job = MockJobData.detail(id, lat, lng);
                    if (job != null) {
                        cb.onSuccess(job);
                    } else {
                        cb.onError("Việc làm không còn tồn tại");
                    }
                }
            }, MOCK_DELAY_MS);
            return;
        }

        enqueue(api().detail(id, lat, lng), cb);
    }

    public void recommendations(final long userId, final double lat,
                                final double lng, final int limit,
                                final Callback<List<Job>> cb) {
        if (USE_MOCK) {
            mainHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    cb.onSuccess(MockJobData.recommendations(lat, lng, limit));
                }
            }, MOCK_DELAY_MS);
            return;
        }

        enqueue(api().recommendations(userId, lat, lng, limit), cb);
    }

    private <T> void enqueue(Call<T> call, final Callback<T> cb) {
        call.enqueue(new retrofit2.Callback<T>() {
            @Override
            public void onResponse(Call<T> call, Response<T> response) {
                if (response.isSuccessful() && response.body() != null) {
                    cb.onSuccess(response.body());
                } else {
                    cb.onError(response.code() == 404
                            ? "Không tìm thấy dữ liệu"
                            : "Lỗi máy chủ (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<T> call, Throwable t) {
                cb.onError("Không kết nối được máy chủ");
            }
        });
    }

    private static String join(List<String> values) {
        if (values == null || values.isEmpty()) return null;

        StringBuilder sb = new StringBuilder();
        for (String v : values) {
            if (sb.length() > 0) sb.append(',');
            sb.append(v);
        }
        return sb.toString();
    }

    private static String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}
