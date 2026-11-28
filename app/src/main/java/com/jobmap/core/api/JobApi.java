package com.jobmap.core.api;

import com.jobmap.core.model.Job;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * API tìm việc dành cho người tìm việc (TV2: danh sách việc, bộ lọc, bản đồ "Gần bạn").
 * TV2 có thể dùng trực tiếp hoặc thêm hàm vào interface này.
 */
public interface JobApi {

    /**
     * Danh sách việc. ownerId = null để lấy của mọi công ty; status = "OPEN" để chỉ lấy việc đang tuyển.
     * category / jobType rỗng hoặc null = không lọc; minSalary = 0 = không lọc (đơn vị triệu VNĐ).
     */
    @GET("api/jobs")
    Call<List<Job>> search(@Query("ownerId") String ownerId, @Query("status") String status,
                           @Query("keyword") String keyword, @Query("category") String category,
                           @Query("jobType") String jobType, @Query("minSalary") int minSalary);

    /** Việc đang tuyển trong bán kính (km) quanh một tọa độ, gần nhất trước, có distanceKm. */
    @GET("api/jobs/nearby")
    Call<List<Job>> nearby(@Query("lat") double lat, @Query("lng") double lng,
                           @Query("radiusKm") double radiusKm, @Query("keyword") String keyword);

    @GET("api/jobs/{id}")
    Call<Job> detail(@Path("id") long id);

    /** Gọi khi người dùng mở chi tiết một tin để tăng lượt xem. */
    @POST("api/jobs/{id}/views")
    Call<Void> increaseViews(@Path("id") long id);
}
