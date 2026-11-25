package com.jobmap.job.api;

import com.jobmap.job.model.Job;
import com.jobmap.job.model.PageResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Các API REST của Module 2 (khớp tài liệu "User Story và Danh sách API").
 * Tham số null sẽ không được gửi lên server (Retrofit bỏ qua).
 */
public interface JobApi {

    /** Tìm và lọc việc làm. industry/experience/workMode có thể là nhiều giá trị cách nhau bằng dấu phẩy. */
    @GET("jobs")
    Call<PageResponse<Job>> search(@Query("keyword") String keyword,
                                   @Query("industry") String industry,
                                   @Query("salaryMin") Double salaryMin,
                                   @Query("salaryMax") Double salaryMax,
                                   @Query("jobType") String jobType,
                                   @Query("workMode") String workMode,
                                   @Query("experience") String experience,
                                   @Query("lat") Double lat,
                                   @Query("lng") Double lng,
                                   @Query("maxDistanceKm") Double maxDistanceKm,
                                   @Query("sortBy") String sortBy,
                                   @Query("page") int page,
                                   @Query("size") int size);

    /** Chi tiết một việc làm. */
    @GET("jobs/{id}")
    Call<Job> detail(@Path("id") long id,
                     @Query("lat") Double lat,
                     @Query("lng") Double lng);

    /** Việc làm gần vị trí hiện tại, sắp xếp từ gần đến xa. */
    @GET("jobs/nearby")
    Call<PageResponse<Job>> nearby(@Query("lat") double lat,
                                   @Query("lng") double lng,
                                   @Query("radiusKm") double radiusKm,
                                   @Query("page") int page,
                                   @Query("size") int size);

    /** Gợi ý AI (do TV4 làm phía server), dùng cho mục "Gợi ý AI cho bạn" ở trang chủ. */
    @GET("seekers/{userId}/recommendations")
    Call<List<Job>> recommendations(@Path("userId") long userId,
                                    @Query("lat") Double lat,
                                    @Query("lng") Double lng,
                                    @Query("limit") int limit);
}
