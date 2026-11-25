
package com.jobmap.map;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public final class LocationHelper {

    public static final double DEFAULT_LAT = 10.7769;
    public static final double DEFAULT_LNG = 106.7009;
    public static final String DEFAULT_LABEL = "Quận 1, TP.HCM";

    public interface Listener {
        void onLocation(double lat, double lng, boolean fromGps);
    }

    private LocationHelper() {
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    public static void fetch(Context context, final Listener listener) {

        if (!hasPermission(context)) {
            listener.onLocation(DEFAULT_LAT, DEFAULT_LNG, false);
            return;
        }

        FusedLocationProviderClient client =
                LocationServices.getFusedLocationProviderClient(context);

        client.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        listener.onLocation(
                                location.getLatitude(),
                                location.getLongitude(),
                                true
                        );
                    } else {
                        listener.onLocation(DEFAULT_LAT, DEFAULT_LNG, false);
                    }
                })
                .addOnFailureListener(e ->
                        listener.onLocation(DEFAULT_LAT, DEFAULT_LNG, false)
                );
    }
}
