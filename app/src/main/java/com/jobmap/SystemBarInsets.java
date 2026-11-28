package com.jobmap;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class SystemBarInsets {

    private SystemBarInsets() {
    }

    public static void applyTo(Activity activity) {
        // Từ Android 15, hệ thống áp dụng chế độ tràn viền với target SDK hiện tại.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return;
        }

        // Dùng layout gốc của Activity để giữ nền hiện tại ở vùng sát thanh hệ thống.
        ViewGroup activityContent = activity.findViewById(android.R.id.content);
        View content = activityContent.getChildAt(0);
        int initialLeft = content.getPaddingLeft();
        int initialTop = content.getPaddingTop();
        int initialRight = content.getPaddingRight();
        int initialBottom = content.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(content, (view, windowInsets) -> {
            Insets safeInsets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());

            // Luôn tính từ padding gốc để các lần gửi insets sau không cộng dồn.
            view.setPadding(initialLeft + safeInsets.left, initialTop + safeInsets.top,
                    initialRight + safeInsets.right, initialBottom + safeInsets.bottom);

            // Giữ thông tin insets để cơ chế bàn phím của cửa sổ tiếp tục hoạt động.
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(content);
    }
}
