package com.jobmap.notification;

import org.junit.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public class FcmNoticeTest {

    @Test
    public void missingTitleOrBodyUsesFallback() {
        FcmNotice notice = new FcmNotice("message", null, "  ", "JobMap", "Thông báo mới");
        assertEquals("JobMap", notice.title);
        assertEquals("Thông báo mới", notice.body);
    }

    @Test
    public void stableIdDeduplicatesEvenWhenContentChanges() {
        FcmNotice first = new FcmNotice("same-id", "Title", "Body", "JobMap", "Fallback");
        FcmNotice retried = new FcmNotice("same-id", "New title", "New body", "JobMap", "Fallback");
        FcmNotice unrelated = new FcmNotice("other-id", "Title", "Body", "JobMap", "Fallback");
        assertEquals(first.key, retried.key);
        assertNotEquals(first.key, unrelated.key);
        assertEquals(TimeUnit.DAYS.toMillis(1), first.retentionMillis);
    }

    @Test
    public void missingIdUsesShortContentFallback() {
        FcmNotice first = new FcmNotice(null, " Tiêu đề ", " Nội dung ", "JobMap", "Fallback");
        FcmNotice retried = new FcmNotice(" ", "Tiêu đề", "Nội dung", "JobMap", "Fallback");
        FcmNotice unrelated = new FcmNotice(null, "Tiêu đề", "Nội dung khác", "JobMap", "Fallback");
        assertEquals(first.key, retried.key);
        assertNotEquals(first.key, unrelated.key);
        assertEquals(TimeUnit.SECONDS.toMillis(30), first.retentionMillis);
    }
}
