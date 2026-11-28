package com.jobmap.job;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.jobmap.job.model.Job;
import com.jobmap.job.ui.JobDetailActivity;
import com.jobmap.application.ApplyActivity;
import com.jobmap.map.DirectionsActivity;

/** Gom các thao tác chuyển màn hình bằng Intent để Fragment/Activity gọi gọn. */
public final class Navigator {
    public static final String EXTRA_JOB = "job";

    private Navigator() { }

    public static void openDetail(Context context, Job job) {
        Intent intent = new Intent(context, JobDetailActivity.class);
        intent.putExtra(EXTRA_JOB, job);          // Job implements Serializable
        context.startActivity(intent);
    }

    /** Màn hình Chỉ đường trong ứng dụng (có nút mở Google Maps). */
    public static void openDirections(Context context, Job job) {
        Intent intent = new Intent(context, DirectionsActivity.class);
        intent.putExtra(EXTRA_JOB, job);
        context.startActivity(intent);
    }

    /** Mở Google Maps dẫn đường; nếu máy không có ứng dụng thì mở bản đồ trên trình duyệt. */
    public static void startGoogleNavigation(Context context, double lat, double lng) {
        startGoogleNavigation(context, lat, lng, null);
    }

    /**
     * Như trên nhưng chọn phương tiện: d = ô tô, l = xe máy, b = xe đạp, w = đi bộ (null = mặc định).
     */
    public static void startGoogleNavigation(Context context, double lat, double lng, String mode) {
        Uri navUri = Uri.parse("google.navigation:q=" + lat + "," + lng + (mode == null ? "" : "&mode=" + mode));
        Intent intent = new Intent(Intent.ACTION_VIEW, navUri);
        intent.setPackage("com.google.android.apps.maps");
        if (intent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(intent);
        } else {
            Uri web = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + lat + "," + lng);
            context.startActivity(new Intent(Intent.ACTION_VIEW, web));
        }
    }

    /** Mở vị trí trong Google Maps (không dẫn đường). */
    public static void openInGoogleMaps(Context context, double lat, double lng, String label) {
        Uri geo = Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + Uri.encode(label) + ")");
        Intent intent = new Intent(Intent.ACTION_VIEW, geo);
        if (intent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(intent);
        } else {
            context.startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=" + lat + "," + lng)));
        }
    }

    /** Điểm nối sang module Ứng tuyển của TV4. Thay phần thân bằng Intent mở ApplyActivity. */
    public static void openApply(Context context, Job job) {
    if (job == null) {
        Toast.makeText(context, "Không tìm thấy thông tin công việc", Toast.LENGTH_SHORT).show();
        return;
    }

    Intent intent = new Intent(context, ApplyActivity.class);
    intent.putExtra("jobTitle", job.getTitle());
    intent.putExtra("companyName", job.getCompanyName());
    context.startActivity(intent);
}
}
