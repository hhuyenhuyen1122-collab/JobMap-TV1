package com.jobmap.core.api;

import java.io.IOException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Callback dùng chung cho Retrofit enqueue (chạy trên luồng UI).
 * Chỉ cần override onSuccess; onError mặc định không làm gì.
 */
public abstract class ApiCallback<T> implements Callback<T> {

    public abstract void onSuccess(T body);

    public void onError(String message) {
    }

    @Override
    public void onResponse(Call<T> call, Response<T> response) {
        if (response.isSuccessful()) {
            onSuccess(response.body());
        } else {
            onError("Lỗi máy chủ (" + response.code() + ")");
        }
    }

    @Override
    public void onFailure(Call<T> call, Throwable t) {
        onError(t instanceof IOException ? "Không kết nối được máy chủ" : String.valueOf(t.getMessage()));
    }
}
