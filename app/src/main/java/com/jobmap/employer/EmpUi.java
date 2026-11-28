package com.jobmap.employer;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.DownloadManager;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.jobmap.R;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.model.Job;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Các hàm tiện ích dùng chung cho UI của module Employer. */
public final class EmpUi {

    public static final String[] CATEGORIES = {
            "Công nghệ thông tin / Phần mềm", "Marketing / Truyền thông", "Tài chính / Ngân hàng",
            "Giáo dục / Đào tạo", "Sản xuất / Kỹ thuật", "Bán lẻ / Dịch vụ", "Y tế / Dược", "Khác"};
    public static final String[] COMPANY_SIZES = {
            "Dưới 100 nhân sự", "100 - 499 nhân sự", "500 - 999 nhân sự", "1.000 - 2.500 nhân sự", "Trên 2.500 nhân sự"};

    private EmpUi() {}

    // ------------------------------------------------------------------ cơ bản
    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static void toast(Context c, String msg) {
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    public static String formatDate(long ms) {
        if (ms <= 0) return "—";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date(ms));
    }

    public static String timeAgo(long ms) {
        long diff = System.currentTimeMillis() - ms;
        long min = diff / 60000;
        if (min < 1) return "Vừa xong";
        if (min < 60) return min + " phút trước";
        long hour = min / 60;
        if (hour < 24) return hour + " giờ trước";
        return (hour / 24) + " ngày trước";
    }

    public static String formatYears(double y) {
        if (y == Math.floor(y)) return ((int) y) + " năm";
        return String.format(Locale.US, "%.1f năm", y);
    }

    /** Chữ cái đầu của tên (lấy từ cuối cùng, hợp với tên Việt Nam), dùng làm avatar. */
    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        String last = parts[parts.length - 1];
        return last.substring(0, 1).toUpperCase(Locale.getDefault());
    }

    /** "Tòa nhà FPT, Cầu Giấy, Hà Nội" -> "Hà Nội" */
    public static String shortPlace(String address) {
        if (address == null || address.trim().isEmpty()) return "Chưa có địa chỉ";
        int idx = address.lastIndexOf(',');
        return idx >= 0 ? address.substring(idx + 1).trim() : address.trim();
    }

    public static double parseDouble(String s, double def) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (Exception e) {
            return def;
        }
    }

    public static int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    // ------------------------------------------------------------------ badge & chip
    private static void badge(TextView tv, String text, int bg, int fg) {
        tv.setText(text);
        tv.setTextColor(fg);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(dp(tv.getContext(), 100));
        tv.setBackground(g);
        int h = dp(tv.getContext(), 10);
        int v = dp(tv.getContext(), 4);
        tv.setPadding(h, v, h, v);
    }

    public static void applyApplicantBadge(TextView tv, String status) {
        String label = Applicant.labelOf(status);
        if (Applicant.APPROVED.equals(status)) badge(tv, label, Color.parseColor("#F3E8FF"), Color.parseColor("#7E22CE"));
        else if (Applicant.INTERVIEW.equals(status)) badge(tv, label, Color.parseColor("#FEF3C7"), Color.parseColor("#B45309"));
        else if (Applicant.HIRED.equals(status)) badge(tv, label, Color.parseColor("#DCFCE7"), Color.parseColor("#15803D"));
        else if (Applicant.REJECTED.equals(status)) badge(tv, label, Color.parseColor("#FEE2E2"), Color.parseColor("#B91C1C"));
        else badge(tv, label, Color.parseColor("#E0F2FE"), Color.parseColor("#0369A1"));
    }

    public static void applyJobBadge(TextView tv, Job job) {
        String text = "● " + job.getStatusLabel();
        if (Job.OPEN.equals(job.status)) badge(tv, text, Color.parseColor("#DCFCE7"), Color.parseColor("#15803D"));
        else if (Job.CLOSED.equals(job.status)) badge(tv, text, Color.parseColor("#F1F5F9"), Color.parseColor("#475569"));
        else badge(tv, text, Color.parseColor("#FEF3C7"), Color.parseColor("#B45309"));
    }

    public interface ChipListener {
        void onChip(int index);
    }

    /** Dựng hàng chip lọc (cuộn ngang) trong một LinearLayout nằm trong HorizontalScrollView. */
    public static void buildChips(Context ctx, final LinearLayout container, String[] labels, int selected,
                                  final ChipListener listener) {
        container.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            TextView t = new TextView(ctx);
            t.setText(labels[i]);
            t.setTextSize(13);
            t.setClickable(true);
            t.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(ctx, 8);
            t.setLayoutParams(lp);
            styleChip(t, i == selected);
            final int idx = i;
            t.setOnClickListener(v -> {
                for (int k = 0; k < container.getChildCount(); k++) {
                    styleChip((TextView) container.getChildAt(k), k == idx);
                }
                listener.onChip(idx);
            });
            container.addView(t);
        }
    }

    private static void styleChip(TextView t, boolean selected) {
        Context c = t.getContext();
        t.setBackgroundResource(selected ? R.drawable.emp_bg_chip_selected : R.drawable.emp_bg_chip);
        t.setTextColor(selected ? Color.WHITE : c.getResources().getColor(R.color.emp_text_secondary));
        t.setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7));
    }

    // ------------------------------------------------------------------ ảnh
    /** Nạp ảnh từ Uri (content:// hoặc file://) có thu nhỏ để không tràn bộ nhớ. */
    public static boolean loadImage(Context ctx, ImageView iv, String uriStr, int reqWidthPx) {
        if (uriStr == null || uriStr.isEmpty()) {
            iv.setImageDrawable(null);
            return false;
        }
        try {
            Uri uri = Uri.parse(uriStr);
            ContentResolver cr = ctx.getContentResolver();
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = cr.openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= reqWidthPx) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            try (InputStream in = cr.openInputStream(uri)) {
                Bitmap bm = BitmapFactory.decodeStream(in, null, opts);
                iv.setImageBitmap(bm);
                return bm != null;
            }
        } catch (Exception e) {
            iv.setImageDrawable(null);
            return false;
        }
    }

    // ------------------------------------------------------------------ Intent: gọi, mail, bản đồ
    public static void dial(Activity act, String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            toast(act, "Ứng viên chưa có số điện thoại");
            return;
        }
        try {
            act.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.trim())));
        } catch (ActivityNotFoundException e) {
            toast(act, "Thiết bị không hỗ trợ gọi điện");
        }
    }

    public static void mail(Activity act, String email) {
        if (email == null || email.trim().isEmpty()) {
            toast(act, "Ứng viên chưa có email");
            return;
        }
        try {
            act.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + email.trim())));
        } catch (ActivityNotFoundException e) {
            toast(act, "Chưa có ứng dụng email");
        }
    }

    /** Mở bản đồ bằng Intent geo: (không cần API key). */
    public static void openMap(Activity act, double lat, double lng, String label, String address) {
        String q;
        if (lat != 0 || lng != 0) {
            q = "geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + Uri.encode(label == null ? "" : label) + ")";
        } else if (address != null && !address.trim().isEmpty()) {
            q = "geo:0,0?q=" + Uri.encode(address.trim());
        } else {
            toast(act, "Chưa có địa chỉ hoặc tọa độ");
            return;
        }
        try {
            act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(q)));
        } catch (ActivityNotFoundException e) {
            toast(act, "Chưa có ứng dụng bản đồ");
        }
    }

    // ------------------------------------------------------------------ CV: xem và tải
    private static boolean isWeb(String uri) {
        return uri.startsWith("http://") || uri.startsWith("https://");
    }

    private static String cvFileName(Applicant a) {
        String n = (a.cvName != null && !a.cvName.trim().isEmpty()) ? a.cvName.trim()
                : "CV_" + a.name.replace(" ", "") + ".pdf";
        return n.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    /** Xem CV bằng ứng dụng đọc PDF / trình duyệt có sẵn trên máy. */
    public static void viewCv(Activity act, Applicant a) {
        if (a.cvUri == null || a.cvUri.isEmpty()) {
            toast(act, "Ứng viên chưa đính kèm CV");
            return;
        }
        Uri uri = Uri.parse(a.cvUri);
        Intent i = new Intent(Intent.ACTION_VIEW);
        if (isWeb(a.cvUri)) i.setData(uri);
        else i.setDataAndType(uri, "application/pdf");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            act.startActivity(i);
        } catch (ActivityNotFoundException e) {
            toast(act, "Không có ứng dụng nào mở được CV");
        }
    }

    /** Tải CV về máy: link http(s) dùng DownloadManager, content:// thì sao chép bằng ContentResolver. */
    public static void downloadCv(final Activity act, final Applicant a) {
        if (a.cvUri == null || a.cvUri.isEmpty()) {
            toast(act, "Ứng viên chưa đính kèm CV");
            return;
        }
        final String fileName = cvFileName(a);
        final Uri uri = Uri.parse(a.cvUri);

        if (isWeb(a.cvUri)) {
            try {
                DownloadManager.Request req = new DownloadManager.Request(uri);
                req.setTitle(fileName);
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setDestinationInExternalFilesDir(act, Environment.DIRECTORY_DOWNLOADS, fileName);
                DownloadManager dm = (DownloadManager) act.getSystemService(Context.DOWNLOAD_SERVICE);
                dm.enqueue(req);
                toast(act, "Đang tải CV...");
            } catch (Exception e) {
                toast(act, "Không tải được CV: " + e.getMessage());
            }
            return;
        }

        new Thread(() -> {
            String result;
            try (InputStream in = act.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IllegalStateException("Không mở được file CV");
                OutputStream out;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                    v.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                    v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/JobMap");
                    Uri dest = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    if (dest == null) throw new IllegalStateException("Không tạo được file trong Downloads");
                    out = act.getContentResolver().openOutputStream(dest);
                } else {
                    File dir = act.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    out = new FileOutputStream(new File(dir, fileName));
                }
                if (out == null) throw new IllegalStateException("Không ghi được file");
                try {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                } finally {
                    out.close();
                }
                result = Build.VERSION.SDK_INT >= 29 ? "Đã lưu CV vào Downloads/JobMap" : "Đã lưu CV vào bộ nhớ ứng dụng";
            } catch (Exception e) {
                result = "Không tải được CV: " + e.getMessage();
            }
            final String msg = result;
            act.runOnUiThread(() -> toast(act, msg));
        }).start();
    }

    // ------------------------------------------------------------------ đổi trạng thái ứng viên
    /** Hộp thoại chọn trạng thái mới cho ứng viên. */
    public static void showStatusDialog(final Activity act, final Applicant a, final Runnable onChanged) {
        new AlertDialog.Builder(act)
                .setTitle("Cập nhật trạng thái")
                .setSingleChoiceItems(Applicant.LABELS, Applicant.indexOf(a.status), (dialog, which) -> {
                    dialog.dismiss();
                    changeStatus(act, a, Applicant.ALL[which], onChanged);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    /** Đổi trạng thái; nếu là "Hẹn phỏng vấn" thì hỏi ngày giờ trước khi lưu. */
    public static void changeStatus(final Activity act, final Applicant a, final String newStatus,
                                    final Runnable onChanged) {
        if (newStatus.equals(a.status) && !Applicant.INTERVIEW.equals(newStatus)) return;
        if (Applicant.INTERVIEW.equals(newStatus)) {
            pickDateTime(act, formatted -> commitStatus(act, a, newStatus, formatted, onChanged));
        } else {
            commitStatus(act, a, newStatus, null, onChanged);
        }
    }

    private static void commitStatus(Activity act, Applicant a, String newStatus, String interviewTime,
                                     Runnable onChanged) {
        boolean ok = EmployerRepository.get(act).updateApplicantStatus(a.id, newStatus, interviewTime);
        if (ok) {
            a.status = newStatus;
            if (interviewTime != null) a.interviewTime = interviewTime;
            toast(act, "Đã chuyển sang: " + Applicant.labelOf(newStatus));
            if (onChanged != null) onChanged.run();
        } else {
            toast(act, "Cập nhật trạng thái thất bại");
        }
    }

    public interface DateTimeCallback {
        void onPicked(String formatted);
    }

    /** DatePickerDialog rồi TimePickerDialog, trả về chuỗi dd/MM/yyyy HH:mm. */
    public static void pickDateTime(final Activity act, final DateTimeCallback cb) {
        final Calendar cal = Calendar.getInstance();
        DatePickerDialog dp = new DatePickerDialog(act, (view, y, m, d) -> {
            cal.set(y, m, d);
            new TimePickerDialog(act, (tv, h, min) -> {
                cal.set(Calendar.HOUR_OF_DAY, h);
                cal.set(Calendar.MINUTE, min);
                cb.onPicked(new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(cal.getTime()));
            }, 9, 0, true).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dp.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dp.setTitle("Chọn ngày phỏng vấn");
        dp.show();
    }
}
