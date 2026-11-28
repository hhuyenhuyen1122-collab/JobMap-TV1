package com.jobmap.server.model;

/** Body của PUT .../status. interviewTime = null thì giữ nguyên lịch cũ. */
public record StatusRequest(String status, String interviewTime) {
}
