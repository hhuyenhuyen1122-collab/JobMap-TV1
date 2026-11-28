package com.jobmap.employer;

import com.jobmap.core.api.StatusRequest;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.model.Company;
import com.jobmap.core.model.Job;
import com.jobmap.core.model.Review;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** API dành cho nhà tuyển dụng (TV3). Lấy bằng ApiClient.of(context, EmployerApi.class). */
public interface EmployerApi {

    // ------------------------------------------------------------ Hồ sơ công ty
    @GET("api/companies/{ownerId}")
    Call<Company> getCompany(@Path("ownerId") String ownerId);

    @PUT("api/companies/{ownerId}")
    Call<Company> updateCompany(@Path("ownerId") String ownerId, @Body Company company);

    // ------------------------------------------------------------ Tin tuyển dụng (CRUD)
    @GET("api/jobs")
    Call<List<Job>> getJobs(@Query("ownerId") String ownerId, @Query("status") String status,
                            @Query("keyword") String keyword);

    @POST("api/jobs")
    Call<Job> createJob(@Body Job job);

    @PUT("api/jobs/{id}")
    Call<Job> updateJob(@Path("id") long id, @Body Job job);

    /** Đóng tin / mở lại / đăng nháp: status = OPEN | CLOSED | DRAFT. */
    @PUT("api/jobs/{id}/status")
    Call<Job> updateJobStatus(@Path("id") long id, @Body StatusRequest body);

    @DELETE("api/jobs/{id}")
    Call<Void> deleteJob(@Path("id") long id);

    // ------------------------------------------------------------ Ứng viên
    @GET("api/applicants")
    Call<List<Applicant>> getApplicants(@Query("ownerId") String ownerId, @Query("jobId") long jobId,
                                        @Query("status") String status, @Query("keyword") String keyword);

    @GET("api/applicants/{id}")
    Call<Applicant> getApplicant(@Path("id") long id);

    /** Đổi trạng thái: NEW / APPROVED / INTERVIEW / HIRED / REJECTED (CV tải qua link cvUri của Applicant). */
    @PUT("api/applicants/{id}/status")
    Call<Applicant> updateApplicantStatus(@Path("id") long id, @Body StatusRequest body);

    // ------------------------------------------------------------ Đánh giá ứng viên
    @GET("api/reviews")
    Call<List<Review>> getReviews(@Query("applicantId") long applicantId, @Query("ownerId") String ownerId);

    @POST("api/reviews")
    Call<Review> saveReview(@Body Review review);
}
