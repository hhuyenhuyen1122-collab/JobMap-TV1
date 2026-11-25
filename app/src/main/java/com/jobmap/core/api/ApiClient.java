package com.jobmap.core.api;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Retrofit dùng chung (bài Retrofit + OkHttp + Gson).
 * Nếu TV3 đã viết ApiClient của khung dùng chung thì xóa file này và dùng của TV3,
 * giữ nguyên hai việc: gắn header X-User-Id và địa chỉ BASE_URL.
 */
public final class ApiClient {
    /** true: chạy bằng dữ liệu mẫu, không cần backend. Đổi thành false khi server sẵn sàng. */
    public static final boolean USE_MOCK = true;

    /** 10.0.2.2 là địa chỉ máy tính khi chạy emulator. Máy thật: dùng IP máy chạy Spring Boot. */
    public static final String BASE_URL = "http://10.0.2.2:8080/api/";

    private static Retrofit retrofit;
    private static long userId = -1;

    private ApiClient() { }

    /** Gọi sau khi đăng nhập để mọi yêu cầu gửi kèm header X-User-Id. */
    public static void setUserId(long id) {
        userId = id;
    }

    public static <T> T create(Class<T> service) {
        if (retrofit == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(new Interceptor() {
                        @Override
                        public okhttp3.Response intercept(Chain chain) throws java.io.IOException {
                            Request.Builder builder = chain.request().newBuilder();
                            if (userId > 0) builder.header("X-User-Id", String.valueOf(userId));
                            return chain.proceed(builder.build());
                        }
                    })
                    .addInterceptor(logging)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(service);
    }
}
