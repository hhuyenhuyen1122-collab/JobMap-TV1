package com.jobmap.map;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.Dash;
import com.google.android.gms.maps.model.Gap;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PatternItem;
import com.google.android.gms.maps.model.PolylineOptions;
import com.jobmap.R;
import com.jobmap.core.util.GeoUtils;
import com.jobmap.job.JobFormat;
import com.jobmap.job.Navigator;
import com.jobmap.job.model.Job;
import com.jobmap.job.ui.ChipUtils;

import java.util.Arrays;
import java.util.List;

/**
 * Chỉ đường: hiện điểm đi/đến, ước tính thời gian theo phương tiện (đường chim bay) và mở Google Maps
 * bằng Intent để dẫn đường thật. Không dùng Directions API nên không cần dịch vụ trả phí.
 */
public class DirectionsActivity extends AppCompatActivity implements OnMapReadyCallback {
    /** Tên, vận tốc ước tính (km/h), mã mode của Google Maps (l = xe máy, d = ô tô, w = đi bộ). */
    private static final String[] MODE_NAMES = {"Xe máy", "Ô tô", "Đi bộ"};
    private static final double[] MODE_SPEED = {20, 25, 5};
    private static final String[] MODE_CODE = {"l", "d", "w"};

    private Job job;
    private LocationRequester locationRequester;
    private GoogleMap map;
    private LinearLayout layoutModes;
    private TextView tvOrigin, tvDestination, tvSummary, tvFastest, tvPlace;

    private double userLat = LocationHelper.DEFAULT_LAT;
    private double userLng = LocationHelper.DEFAULT_LNG;
    private boolean swapped = false;       // false: từ vị trí của bạn tới công ty
    private double km = 0;
    private int modeIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_directions);
        locationRequester = new LocationRequester(this, this);
        job = (Job) getIntent().getSerializableExtra(Navigator.EXTRA_JOB);
        if (job == null) {
            finish();
            return;
        }

        layoutModes = findViewById(R.id.layoutModes);
        tvOrigin = findViewById(R.id.tvOrigin);
        tvDestination = findViewById(R.id.tvDestination);
        tvSummary = findViewById(R.id.tvSummary);
        tvFastest = findViewById(R.id.tvFastest);
        tvPlace = findViewById(R.id.tvPlace);
        ((TextView) findViewById(R.id.tvSubtitle)).setText("Đến " + job.getCompanyName());

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnSwap).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                swapped = !swapped;
                refresh();
            }
        });
        findViewById(R.id.btnStart).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Navigator.startGoogleNavigation(DirectionsActivity.this, destLat(), destLng(), MODE_CODE[modeIndex]);
            }
        });
        findViewById(R.id.btnOpenMaps).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Navigator.openInGoogleMaps(DirectionsActivity.this, destLat(), destLng(),
                        swapped ? "Vị trí của bạn" : job.getCompanyName());
            }
        });

        buildModeChips();
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        locationRequester.request(new LocationHelper.Listener() {
            @Override
            public void onLocation(double la, double ln, boolean fromGps) {
                userLat = la;
                userLng = ln;
                refresh();
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        map.getUiSettings().setMapToolbarEnabled(false);
        refresh();
    }

    private double destLat() { return swapped ? userLat : job.getLat(); }

    private double destLng() { return swapped ? userLng : job.getLng(); }

    private void buildModeChips() {
        for (int i = 0; i < MODE_NAMES.length; i++) {
            final int index = i;
            TextView chip = ChipUtils.selectableChip(layoutModes, MODE_NAMES[i], String.valueOf(i), i == 0, false,
                    new Runnable() {
                        @Override public void run() {
                            modeIndex = Integer.parseInt(ChipUtils.selectedKey(layoutModes, "0"));
                            showSummary();
                        }
                    });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ChipUtils.dp(this, 8);
            chip.setLayoutParams(lp);
        }
    }

    /** Tính lại khoảng cách và vẽ lại bản đồ theo chiều đi hiện tại. */
    private void refresh() {
        km = Math.round(GeoUtils.distanceKm(userLat, userLng, job.getLat(), job.getLng()) * 10) / 10.0;
        String you = "Vị trí của bạn";
        tvOrigin.setText(swapped ? job.getCompanyName() : you);
        tvDestination.setText(swapped ? you : job.getCompanyName());
        tvPlace.setText((swapped ? you : job.getCompanyName()) + "\n" + (swapped ? "" : job.getAddress()));
        showSummary();
        drawRoute();
    }

    private void showSummary() {
        int minutes = Math.max(1, (int) Math.round(km / MODE_SPEED[modeIndex] * 60));
        tvSummary.setText(minutes + " phút • " + JobFormat.distance(km));
        // "Nhanh nhất" nếu phương tiện đang chọn là chậm nhất? Hiện khi là xe máy hoặc ô tô (nhanh hơn đi bộ)
        tvFastest.setVisibility(modeIndex == 0 || modeIndex == 1 ? View.VISIBLE : View.GONE);
    }

    private void drawRoute() {
        if (map == null) return;
        map.clear();
        LatLng you = new LatLng(userLat, userLng);
        LatLng company = new LatLng(job.getLat(), job.getLng());
        map.addMarker(new MarkerOptions().position(you).title("Vị trí của bạn"));
        map.addMarker(new MarkerOptions().position(company).title(job.getCompanyName()));
        List<PatternItem> dashed = Arrays.<PatternItem>asList(new Dash(24), new Gap(14));
        map.addPolyline(new PolylineOptions().add(you, company)
                .color(androidx.core.content.ContextCompat.getColor(this, R.color.jm_primary)).width(8f).pattern(dashed));
        LatLngBounds bounds = new LatLngBounds.Builder().include(you).include(company).build();
        map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, ChipUtils.dp(this, 64)));
    }
}
