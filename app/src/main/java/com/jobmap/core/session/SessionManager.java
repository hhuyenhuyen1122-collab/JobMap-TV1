package com.jobmap.core.session;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Lưu phiên đăng nhập bằng SharedPreferences (TV3 viết, cả nhóm dùng).
 *
 * TV1 (đăng nhập, Firebase Authentication) gọi sau khi đăng nhập thành công:
 *     SessionManager.saveLogin(ctx, firebaseUser.getUid(), SessionManager.ROLE_EMPLOYER, name, email);
 * và khi đăng xuất: SessionManager.logout(ctx).
 * Các module khác chỉ đọc: getUserId(ctx), getRole(ctx)...
 */
public final class SessionManager {
    private static final String PREF = "jobmap_session";
    private static final String K_UID = "user_id";
    private static final String K_ROLE = "role";
    private static final String K_NAME = "name";
    private static final String K_EMAIL = "email";

    public static final String ROLE_EMPLOYER = "EMPLOYER";
    public static final String ROLE_CANDIDATE = "CANDIDATE";

    /** Chạy thử khi chưa có màn đăng nhập: coi như đang đăng nhập bằng nhà tuyển dụng mẫu. */
    public static final String DEMO_OWNER = "demo_employer";
    public static final String DEMO_ROLE = ROLE_EMPLOYER;

    private SessionManager() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static void saveLogin(Context c, String userId, String role, String name, String email) {
        prefs(c).edit().putString(K_UID, userId).putString(K_ROLE, role)
                .putString(K_NAME, name).putString(K_EMAIL, email).apply();
    }

    public static boolean isLoggedIn(Context c) {
        return !prefs(c).getString(K_UID, "").isEmpty();
    }

    /** uid người dùng (rỗng nếu chưa đăng nhập). */
    public static String getUserId(Context c) {
        return prefs(c).getString(K_UID, "");
    }

    /** Mã nhà tuyển dụng dùng làm ownerId; chưa đăng nhập thì dùng tài khoản mẫu. */
    public static String getOwnerId(Context c) {
        String id = getUserId(c);
        return id.isEmpty() ? DEMO_OWNER : id;
    }

    public static String getRole(Context c) {
        String r = prefs(c).getString(K_ROLE, "");
        return r.isEmpty() ? DEMO_ROLE : r;
    }

    public static boolean isEmployer(Context c) {
        return ROLE_EMPLOYER.equals(getRole(c));
    }

    public static String getName(Context c) {
        return prefs(c).getString(K_NAME, "");
    }

    public static String getEmail(Context c) {
        return prefs(c).getString(K_EMAIL, "");
    }

    public static void logout(Context c) {
        prefs(c).edit().clear().apply();
    }
}
