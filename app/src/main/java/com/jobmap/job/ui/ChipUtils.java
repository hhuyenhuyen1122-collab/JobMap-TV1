package com.jobmap.job.ui;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.jobmap.R;

import java.util.ArrayList;
import java.util.List;

/** Tạo và đọc trạng thái các chip (TextView có kiểu JM.Chip.*), dùng cho bộ lọc và nhãn thẻ việc. */
public final class ChipUtils {
    private ChipUtils() { }

    public static int dp(Context context, int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics());
    }

    /** Chip kiểu tag (nền xám xanh nhạt) hiển thị trên thẻ việc làm. */
    public static TextView tagChip(Context context, String text) {
        TextView tv = new TextView(context, null, 0, R.style.JM_Chip_Tag);
        tv.setText(text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(context, 6);
        tv.setLayoutParams(lp);
        return tv;
    }

    /**
     * Chip lọc có thể chọn. key được lưu vào tag của view để đọc lại.
     * multi = true: chọn nhiều; false: chỉ chọn một chip trong nhóm.
     */
    public static TextView selectableChip(final ViewGroup group, String label, String key,
                                          boolean selected, final boolean multi, final Runnable onChange) {
        Context context = group.getContext();
        final TextView tv = new TextView(context, null, 0, R.style.JM_Chip_Filter);
        tv.setText(label);
        tv.setTag(key);
        tv.setSelected(selected);
        tv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (multi) {
                    v.setSelected(!v.isSelected());
                } else {
                    for (int i = 0; i < group.getChildCount(); i++) group.getChildAt(i).setSelected(false);
                    v.setSelected(true);
                }
                if (onChange != null) onChange.run();
            }
        });
        group.addView(tv);
        return tv;
    }

    /** Danh sách key của các chip đang được chọn trong nhóm. */
    public static List<String> selectedKeys(ViewGroup group) {
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.isSelected() && child.getTag() != null) keys.add(child.getTag().toString());
        }
        return keys;
    }

    /** Key của chip được chọn (nhóm chọn một), hoặc defaultKey nếu chưa chọn gì. */
    public static String selectedKey(ViewGroup group, String defaultKey) {
        List<String> keys = selectedKeys(group);
        return keys.isEmpty() ? defaultKey : keys.get(0);
    }
}
