package com.jobmap.core.api;

import com.jobmap.core.model.Applicant;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * API nộp hồ sơ ứng tuyển (TV4: ApplyActivity, danh sách "việc đã ứng tuyển").
 * Quy trình: submit(...) -> nhận Applicant có id -> uploadCv(id, file).
 */
public interface ApplicationApi {

    /** Nộp hồ sơ vào một tin (đặt jobId, candidateId = uid người dùng, name, email, phone, ...). */
    @POST("api/applicants")
    Call<Applicant> submit(@Body Applicant applicant);

    /** Đính kèm CV: MultipartBody.Part.createFormData("file", "cv.pdf", requestBody). */
    @Multipart
    @POST("api/applicants/{id}/cv")
    Call<Applicant> uploadCv(@Path("id") long id, @Part MultipartBody.Part file);

    /** Các hồ sơ mà một người tìm việc đã nộp (kèm trạng thái hiện tại để hiện tiến độ). */
    @GET("api/applicants/mine")
    Call<List<Applicant>> mine(@Query("candidateId") String candidateId);

    @GET("api/applicants/{id}")
    Call<Applicant> detail(@Path("id") long id);
}
