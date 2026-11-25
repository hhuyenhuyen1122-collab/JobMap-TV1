package com.jobmap.map;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.tabs.TabLayout;
import com.jobmap.R;
import com.jobmap.favorite.FavoriteDbHelper;
import com.jobmap.job.JobFormat;
import com.jobmap.job.Navigator;
import com.jobmap.job.adapter.JobAdapter;
import com.jobmap.job.data.JobRepository;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;

import java.util.List;
import java.util.Locale;

/**
 * Vị trí công ty: bản đồ thu nhỏ có marker, khoảng cách và thời gian di chuyển bằng các phương tiện,
 * danh sách việc đang tuyển của công ty. Nhận Job qua Intent (Serializable).
 */
public class CompanyLocationActivity extends AppCompatActivity implements OnMapReadyCallback, JobAdapter.Listener {
    private final JobRepository repository = new JobRepository();
    private FavoriteDbHelper db;
    private LocationRequester locationRequester;
    private JobAdapter cardAdapter;
    private Job job;
    private int jobCount = 0;

    private LinearLayout layoutTransport, layoutCompanyJobs;
    private TextView tvDistance, tvTravel, tvJobsCount;
    private ScrollView scroll;
    private double lat = LocationHelper.DEFAULT_LAT;
    private double lng = LocationHelper.DEFAULT_LNG;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_company_location);
        db = new FavoriteDbHelper(this);
        locationRequester = new LocationRequester(this, this);
        job = (Job) getIntent().getSerializableExtra(Navigator.EXTRA_JOB);
        if (job == null) {
            finish();
            return;
        }

        scroll = findViewById(R.id.scroll);
        layoutTransport = findViewById(R.id.layoutTransport);
        layoutCompanyJobs = findViewById(R.id.layoutCompanyJobs);
        tvDistance = findViewById(R.id.tvDistance);
        tvTravel = findViewById(R.id.tvTravel);
        tvJobsCount = findViewById(R.id.tvJobsCount);
        cardAdapter = new JobAdapter(this, JobAdapter.Mode.HOME, this);

        ((TextView) findViewById(R.id.tvLogo)).setText(JobFormat.initial(job.getCompanyName()));
        ((TextView) findViewById(R.id.tvCompany)).setText(job.getCompanyName());
        ((TextView) findViewById(R.id.tvIndustry)).setText(job.getIndustry());
        TextView tvRating = findViewById(R.id.tvRating);
        tvRating.setText("★ " + String.format(Locale.US, "%.1f", job.getCompanyRating()));
        tvRating.setVisibility(job.getCompanyRating() > 0 ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.tvAddress)).setText("Trụ sở: " + (job.getCompanyAddress() == null ? job.getAddress() : job.getCompanyAddress()));

        setupTabs();
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnShare).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, job.getCompanyName() + " - " + job.getAddress());
                startActivity(Intent.createChooser(send, "Chia sẻ vị trí"));
            }
        });
        findViewById(R.id.btnDirections).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Navigator.openDirections(CompanyLocationActivity.this, job); }
        });
        findViewById(R.id.btnViewJobs).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                scroll.post(new Runnable() {
                    @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); }
                });
            }
        });

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        locationRequester.request(new LocationHelper.Listener() {
            @Override
            public void onLocation(double la, double ln, boolean fromGps) {
                lat = la;
                lng = ln;
                showTravel();
                loadCompanyJobs();
            }
        });
    }

    /** Ba tab như Figma. Chỉ tab "Vị trí & Tiện ích" có nội dung; Tuyển dụng cuộn tới danh sách việc. */
    private void setupTabs() {
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.addTab(tabs.newTab().setText("Vị trí & Tiện ích"));
        tabs.addTab(tabs.newTab().setText("Tuyển dụng"));
        tabs.addTab(tabs.newTab().setText("Đánh giá"));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 1) {
                    scroll.post(new Runnable() {
                        @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); }
                    });
                } else if (tab.getPosition() == 2) {
                    Toast.makeText(CompanyLocationActivity.this, "Đánh giá do module Đánh giá (TV4) phụ trách", Toast.LENGTH_SHORT).show();
                }
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) { }

            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    @Override
    public void onMapReady(com.google.android.gms.maps.GoogleMap googleMap) {
        LatLng pos = new LatLng(job.getLat(), job.getLng());
        googleMap.addMarker(new MarkerOptions().position(pos).title(job.getCompanyName()));
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 15f));
        googleMap.getUiSettings().setMapToolbarEnabled(false);
    }

    /** Khoảng cách đường chim bay và thời gian ước tính theo từng phương tiện. */
    private void showTravel() {
        double km = com.jobmap.core.util.GeoUtils.distanceKm(lat, lng, job.getLat(), job.getLng());
        km = Math.round(km * 10) / 10.0;
        tvDistance.setText(JobFormat.distanceFromYou(km));
        tvTravel.setText(JobFormat.travelTime(km));

        layoutTransport.removeAllViews();
        String[] labels = {"Xe máy", "Xe buýt", "Ô tô"};
        double[] speed = {20, 14, 25};
        for (int i = 0; i < labels.length; i++) {
            int minutes = Math.max(1, (int) Math.round(km / speed[i] * 60));
            TextView chip = new TextView(this, null, 0, R.style.JM_Chip_Tag);
            chip.setText(labels[i] + " ~" + minutes + " phút");
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = com.jobmap.job.ui.ChipUtils.dp(this, 8);
            chip.setLayoutParams(lp);
            layoutTransport.addView(chip);
        }
    }

    private void loadCompanyJobs() {
        JobFilter f = new JobFilter();
        f.setKeyword(job.getCompanyName());
        repository.search(f, lat, lng, true, 0, 5, new JobRepository.Callback<PageResponse<Job>>() {
            @Override
            public void onSuccess(PageResponse<Job> data) {
                List<Job> items = data.getItems();
                jobCount = data.getTotalItems();
                cardAdapter.setJobs(items);
                cardAdapter.setSavedIds(db.getFavoriteIds());
                layoutCompanyJobs.removeAllViews();
                for (int i = 0; i < cardAdapter.getCount(); i++) {
                    layoutCompanyJobs.addView(cardAdapter.getView(i, null, layoutCompanyJobs));
                }
                tvJobsCount.setText(jobCount + " việc làm");
                ((TextView) findViewById(R.id.btnViewJobs)).setText("Xem " + jobCount + " việc làm đang tuyển");
            }

            @Override public void onError(String message) { }
        });
    }

    // ---- JobAdapter.Listener ----
    @Override public void onItemClick(Job j) { Navigator.openDetail(this, j); }

    @Override
    public void onBookmarkClick(Job j) {
        db.toggleFavorite(j);
        loadCompanyJobs();
    }

    @Override public void onPrimaryClick(Job j) { Navigator.openApply(this, j); }

    @Override public void onSecondaryClick(Job j) { Navigator.openDetail(this, j); }
}
