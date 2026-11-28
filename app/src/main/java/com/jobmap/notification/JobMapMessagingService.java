package com.jobmap.notification;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class JobMapMessagingService extends FirebaseMessagingService {

    private static final String TAG = "JobMapFcm";

    public static void requestCurrentToken() {
        // Lấy token kể cả khi người dùng chưa cấp quyền hiển thị thông báo.
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                onTokenAvailable(task.getResult());
            } else {
                Log.w(TAG, "FCM registration token unavailable.");
            }
        });
    }

    @Override
    public void onNewToken(@NonNull String token) {
        onTokenAvailable(token);
    }

    private static void onTokenAvailable(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }
        // Điểm nối với backend: khi có hợp đồng, gắn token với tài khoản đã đăng nhập.
        // Cả lần lấy ban đầu và lần đổi token đều đi qua đây. Không ghi giá trị token vào log.
        Log.i(TAG, "FCM registration token available.");
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        // Chỉ dùng phần notification chuẩn. Chờ schema nhóm trước khi xử lý data nghiệp vụ.
        RemoteMessage.Notification notification = message.getNotification();
        if (notification != null) {
            JobMapNotifications.show(this, message.getMessageId(),
                    notification.getTitle(), notification.getBody());
        }
    }
}
