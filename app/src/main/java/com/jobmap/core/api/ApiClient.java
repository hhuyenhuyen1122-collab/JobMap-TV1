package com.jobmap.core.api;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Retrofit + OkHttp + Gson dùng chung toàn app (TV3 viết, cả nhóm dùng).
 *
 * Mỗi module có interface API riêng, lấy ra bằng:
 *     EmployerApi api = ApiClient.of(context, EmployerApi.class);
 *     JobApi      api = ApiClient.of(context, JobApi.class);
 *     api.xxx(...).enqueue(new ApiCallback<T>() { onSuccess(...) / onError(...) });
 *
 * Địa chỉ máy chủ mặc định http://10.0.2.2:8080/ (10.0.2.2 = máy tính đang chạy emulator).
 * Điện thoại thật: ApiClient.setBaseUrl(ctx, "http://192.168.x.x:8080/") với IP máy chạy Spring Boot.
 */
public final class ApiClient {
    public static final String DEFAULT_BASE_URL = "http://10.0.2.2:8080/";
    private static final String PREF = "jobmap_api";
    private static final String KEY_URL = "base_url";

    /** Đặt false để chạy hoàn toàn offline (chỉ dùng SQLite trong máy). */
    public static boolean ENABLED = true;

    private static Retrofit retrofit;
    private static final Map<Class<?>, Object> services = new HashMap<>();
    private static String baseUrl;


    private static Context appContext;

    public static void init(Context c) {
        appContext = c.getApplicationContext();
    }

    public static <T> T of(Class<T> api) {
        return of(appContext, api);
    }
    private ApiClient() {}

    public static synchronized String getBaseUrl(Context c) {
        if (baseUrl == null) {
            SharedPreferences p = c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
            baseUrl = p.getString(KEY_URL, DEFAULT_BASE_URL);
        }
        return baseUrl;
    }

    public static synchronized void setBaseUrl(Context c, String url) {
        if (!url.endsWith("/")) url = url + "/";
        c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putString(KEY_URL, url).apply();
        baseUrl = url;
        retrofit = null;       // tạo lại Retrofit với địa chỉ mới
        services.clear();
    }

    private static Retrofit retrofit(Context c) {
        if (retrofit == null) {
            HttpLoggingInterceptor log = new HttpLoggingInterceptor();
            log.setLevel(HttpLoggingInterceptor.Level.BASIC);
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(6, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .addInterceptor(log)
                    .build();
            retrofit = new Retrofit.Builder()
                    .baseUrl(getBaseUrl(c))
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    /** Lấy (và cache) một interface Retrofit bất kỳ. */
    @SuppressWarnings("unchecked")
    public static synchronized <T> T of(Context c, Class<T> apiClass) {
        Object s = services.get(apiClass);
        if (s == null) {
            s = retrofit(c.getApplicationContext()).create(apiClass);
            services.put(apiClass, s);
        }
        return (T) s;
    }

    /** "/api/applicants/5/cv" -> "http://10.0.2.2:8080/api/applicants/5/cv" (đường dẫn đầy đủ thì giữ nguyên). */
    public static String absoluteUrl(Context c, String path) {
        if (path == null || path.isEmpty()) return "";
        if (path.startsWith("http://") || path.startsWith("https://")) return path;
        String base = getBaseUrl(c);
        return path.startsWith("/") ? base + path.substring(1) : base + path;
    }
}
