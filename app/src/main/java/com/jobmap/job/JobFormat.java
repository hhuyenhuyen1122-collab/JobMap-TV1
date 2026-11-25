package com.jobmap.job;

import com.jobmap.job.model.Job;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Chuyển dữ liệu việc làm thành chuỗi hiển thị đúng kiểu trong thiết kế Figma. */
public final class JobFormat {
    private JobFormat() { }

    /** "22 - 32 triệu" */
    public static String salary(Job job) {
        if (job.getSalaryMin() <= 0 && job.getSalaryMax() <= 0) return "Thỏa thuận";
        return number(job.getSalaryMin()) + " - " + number(job.getSalaryMax()) + " triệu";
    }

    /** "25 - 35 triệu/tháng" */
    public static String salaryPerMonth(Job job) {
        String s = salary(job);
        return "Thỏa thuận".equals(s) ? s : s + "/tháng";
    }

    /** "25 Tr" dùng cho marker trên bản đồ. */
    public static String salaryShort(Job job) {
        return number(job.getSalaryMax() > 0 ? job.getSalaryMax() : job.getSalaryMin()) + " Tr";
    }

    private static String number(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.1f", v);
    }

    /** "2.5 km" hoặc "900 m" */
    public static String distance(double km) {
        if (km < 0) return "";
        if (km < 1) return ((int) Math.round(km * 1000)) + " m";
        return String.format(Locale.US, "%.1f km", km);
    }

    /** "Cách bạn 2.5 km" */
    public static String distanceFromYou(double km) {
        return km < 0 ? "" : "Cách bạn " + distance(km);
    }

    /** Số phút di chuyển bằng xe máy, giả định 20 km/h. */
    public static int bikeMinutes(double km) {
        return Math.max(1, (int) Math.round(km / 20.0 * 60));
    }

    /** "~6 phút" */
    public static String travelTime(double km) {
        return km < 0 ? "" : "~" + bikeMinutes(km) + " phút";
    }

    /** "15 phút trước", "2 giờ trước", "3 ngày trước" từ chuỗi thời gian ISO 8601. */
    public static String timeAgo(String isoTime) {
        if (isoTime == null || isoTime.isEmpty()) return "";
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            Date d = f.parse(isoTime.length() > 19 ? isoTime.substring(0, 19) : isoTime);
            long minutes = (System.currentTimeMillis() - d.getTime()) / 60000;
            if (minutes < 1) return "Vừa xong";
            if (minutes < 60) return minutes + " phút trước";
            if (minutes < 60 * 24) return (minutes / 60) + " giờ trước";
            return (minutes / (60 * 24)) + " ngày trước";
        } catch (ParseException e) {
            return "";
        }
    }

    /** Chữ cái đầu của tên công ty, dùng làm logo giữ chỗ. */
    public static String initial(String companyName) {
        return (companyName == null || companyName.trim().isEmpty())
                ? "?" : companyName.trim().substring(0, 1).toUpperCase(Locale.getDefault());
    }

    /** "Toàn thời gian" / "Bán thời gian" */
    public static String jobType(String code) {
        return "PART_TIME".equals(code) ? "Bán thời gian" : "Toàn thời gian";
    }

    public static String workMode(String code) {
        if ("HYBRID".equals(code)) return "Hybrid";
        if ("REMOTE".equals(code)) return "Remote";
        return "Onsite";
    }

    public static String experience(String code) {
        if (code == null) return "Không yêu cầu";
        switch (code) {
            case "UNDER_1": return "Dưới 1 năm";
            case "1_TO_3": return "1 - 3 năm";
            case "3_TO_5": return "3 - 5 năm";
            case "MANAGER": return "Quản lý / Trưởng nhóm";
            default: return "Không yêu cầu";
        }
    }
}
