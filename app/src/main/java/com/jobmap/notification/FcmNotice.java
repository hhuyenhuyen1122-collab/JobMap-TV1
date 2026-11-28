package com.jobmap.notification;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

final class FcmNotice {

    final String title;
    final String body;
    final String key;
    final long retentionMillis;

    FcmNotice(String messageId, String title, String body, String fallbackTitle, String fallbackBody) {
        this.title = textOrFallback(title, fallbackTitle);
        this.body = textOrFallback(body, fallbackBody);

        // Ưu tiên ID FCM. Khi thiếu ID, chỉ chống trùng theo nội dung trong thời gian ngắn.
        if (messageId != null && !messageId.trim().isEmpty()) {
            key = "message:" + fingerprint(messageId);
            retentionMillis = TimeUnit.DAYS.toMillis(1);
        } else {
            key = "content:" + fingerprint(this.title.length() + ":" + this.title + this.body);
            retentionMillis = TimeUnit.SECONDS.toMillis(30);
        }
    }

    private static String textOrFallback(String text, String fallback) {
        String trimmed = text == null ? "" : text.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private static UUID fingerprint(String value) {
        return UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
    }
}
