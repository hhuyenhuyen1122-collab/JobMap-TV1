package com.jobmap.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.jobmap.MainActivity;
import com.jobmap.R;

import java.util.Map;

public final class JobMapNotifications {

    private static final String HISTORY_PREFS = "jobmap_fcm_notification_history";
    private static final int MAX_HISTORY = 128;
    private static final int NOTIFICATION_ID = 1;

    private JobMapNotifications() {
    }

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel(
                    context.getString(R.string.jobmap_fcm_channel_id),
                    context.getString(R.string.jobmap_fcm_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    static synchronized boolean show(Context context, String messageId, String title, String body) {
        String channelId = context.getString(R.string.jobmap_fcm_channel_id);
        createChannel(context);

        // Kiểm tra lại quyền và trạng thái kênh lúc nhận tin, kể cả khi app ở nền.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = manager.getNotificationChannel(channelId);
            if (channel == null || channel.getImportance() == NotificationManager.IMPORTANCE_NONE) {
                return false;
            }
        }

        FcmNotice notice = new FcmNotice(messageId, title, body,
                context.getString(R.string.app_name), context.getString(R.string.jobmap_fcm_fallback_body));
        SharedPreferences history = context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        if (history.getLong(notice.key, 0) > now) {
            return false;
        }

        Intent openApp = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent clickIntent = PendingIntent.getActivity(context, 0, openApp,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_jobmap_notification)
                .setContentTitle(notice.title)
                .setContentText(notice.body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(notice.body))
                .setContentIntent(clickIntent)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true);

        try {
            manager.notify(notice.key, NOTIFICATION_ID, builder.build());
        } catch (SecurityException permissionRevoked) {
            // Quyền có thể bị thu hồi sau lần kiểm tra ở trên.
            return false;
        }
        rememberPosted(history, notice, now);
        return true;
    }

    private static void rememberPosted(SharedPreferences history, FcmNotice notice, long now) {
        // Chỉ ghi dấu sau khi đã đăng. Dọn mục hết hạn và giới hạn lịch sử trên thiết bị.
        SharedPreferences.Editor editor = history.edit();
        int active = 0;
        long earliestExpiry = Long.MAX_VALUE;
        String oldestKey = null;
        for (Map.Entry<String, ?> entry : history.getAll().entrySet()) {
            long expiry = (long) entry.getValue();
            if (expiry <= now) {
                editor.remove(entry.getKey());
            } else {
                active++;
                if (expiry < earliestExpiry) {
                    earliestExpiry = expiry;
                    oldestKey = entry.getKey();
                }
            }
        }
        if (active >= MAX_HISTORY && oldestKey != null) {
            editor.remove(oldestKey);
        }
        editor.putLong(notice.key, now + notice.retentionMillis).apply();
    }
}
