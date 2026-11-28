package com.jobmap.core.api;

/** Body của PUT .../status. interviewTime = null thì server giữ nguyên lịch cũ. */
public class StatusRequest {
    public String status;
    public String interviewTime;

    public StatusRequest(String status, String interviewTime) {
        this.status = status;
        this.interviewTime = interviewTime;
    }
}
