package com.jobmap.core.util;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Android 15+ (targetSdk 35 trở lên) bắt buộc vẽ tràn viền (edge-to-edge) nên app bị thanh trạng thái
 * và thanh điều hướng của điện thoại đè lên. Hàm này thêm padding đúng bằng kích thước các thanh đó.
 */
public final class InsetsUtil {
    private InsetsUtil() { }

    /**
     * @param root      view gốc của màn hình (android.R.id.content)
     * @param padBottom true: chừa cả thanh điều hướng phía dưới; false: để view con tự xử lý (BottomNavigationView)
     */
    public static void apply(View root, final boolean padBottom) {
        final int l = root.getPaddingLeft();
        final int t = root.getPaddingTop();
        final int r = root.getPaddingRight();
        final int b = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + (padBottom ? bars.bottom : 0));
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }
}