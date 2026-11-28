package com.jobmap.core.util;

/** Khoảng cách giữa hai tọa độ bằng công thức Haversine (Java thuần, giống phía server). */
public final class DistanceUtil {
    private static final double EARTH_RADIUS_KM = 6371.0088;

    private DistanceUtil() {}

    public static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** "850 m" hoặc "2,4 km" để hiển thị. */
    public static String format(double km) {
        if (km < 1) return Math.round(km * 1000) + " m";
        return String.format(java.util.Locale.US, "%.1f km", km);
    }
}
