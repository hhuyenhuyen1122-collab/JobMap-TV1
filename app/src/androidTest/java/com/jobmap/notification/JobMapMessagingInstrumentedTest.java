package com.jobmap.notification;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.messaging.FirebaseMessaging;
import com.jobmap.R;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class JobMapMessagingInstrumentedTest {

    @Test
    public void getsRegistrationTokenFromConfiguredFirebaseApp() {
        // Chỉ xác nhận token tồn tại. Không đưa giá trị token hay lỗi gốc vào báo cáo test.
        String token;
        try {
            token = Tasks.await(FirebaseMessaging.getInstance().getToken(), 90, TimeUnit.SECONDS);
        } catch (Exception failure) {
            throw new AssertionError("Could not obtain an FCM token: " + failure.getClass().getSimpleName());
        }
        assertTrue("Firebase must return a nonempty token", token != null && !token.isEmpty());
    }

    @Test
    public void postsLocalNotificationWithFallbackAndSuppressesDuplicate() {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        NotificationManager manager = app.getSystemService(NotificationManager.class);
        String messageId = UUID.randomUUID().toString();
        String title = app.getString(R.string.app_name);
        String body = app.getString(R.string.jobmap_fcm_fallback_body);
        FcmNotice notice = new FcmNotice(messageId, null, "", title, body);

        // Dùng đúng bộ hiển thị của service, không gửi tin từ server trong test này.
        try {
            assertTrue("Grant notification permission before this test",
                    JobMapNotifications.show(app, messageId, null, ""));
            StatusBarNotification posted = waitForNotification(manager, notice.key);
            assertNotNull("Notification should be visible to Android", posted);
            assertEquals(title, posted.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE).toString());
            assertEquals(body, posted.getNotification().extras.getCharSequence(Notification.EXTRA_TEXT).toString());
            manager.cancel(posted.getTag(), posted.getId());
            assertFalse("The same FCM ID must stay deduplicated after dismissal",
                    JobMapNotifications.show(app, messageId, "Another title", "Another body"));
        } finally {
            for (StatusBarNotification item : manager.getActiveNotifications()) {
                if (notice.key.equals(item.getTag())) {
                    manager.cancel(item.getTag(), item.getId());
                }
            }
        }
    }

    private StatusBarNotification waitForNotification(NotificationManager manager, String key) {
        long deadline = SystemClock.elapsedRealtime() + 5000;
        do {
            for (StatusBarNotification item : manager.getActiveNotifications()) {
                if (key.equals(item.getTag())) {
                    return item;
                }
            }
            SystemClock.sleep(100);
        } while (SystemClock.elapsedRealtime() < deadline);
        return null;
    }
}
