package com.jobmap.map;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;
import com.jobmap.favorite.FavoriteDbHelper;
import com.jobmap.job.JobFormat;
import com.jobmap.job.Navigator;
import com.jobmap.job.adapter.JobAdapter;
import com.jobmap.job.adapter.NearbyAdapter;
import com.jobmap.job.data.JobRepository;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;
import com.jobmap.job.ui.ChipUtils;
import com.jobmap.job.ui.FilterActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * "Việc làm gần bạn": lấy vị trí GPS, tải việc trong bán kính 10 km một lần, rồi lọc theo bán kính
 * đã chọn (1, 3, 5, 10 km) và sắp xếp phía ứng dụng. Danh sách chia nhóm theo khoảng cách.
 */
public class NearbyActivity extends AppCompatActivity implements JobAdapter.Listener {
    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    public static final String EXTRA_RADIUS = "radius";

    private static final double MAX_RADIUS_KM = 10;
    private static final double[] RADII = {1, 3, 5, 10};

    private final JobRepository repository = new JobRepository();
    private FavoriteDbHelper db;
    private NearbyAdapter adapter;
    private LocationRequester locationRequester;
    private ActivityResultLauncher<Intent> filterLauncher;

    private ListView lvNearby;
    private ProgressBar progress;
    private TextView tvSearchSummary, tvGpsStatus, tvCenter, tvRadiusSelected;
    private LinearLayout layoutRadius, layoutSort;

    private double lat = LocationHelper.DEFAULT_LAT;
    private double lng = LocationHelper.DEFAULT_LNG;
    private boolean fromGps = false;
    private double radiusKm = 3;
    private String sortKey = "NEAR";
    private List<Job> allJobs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby);
        db = new FavoriteDbHelper(this);
        locationRequester = new LocationRequester(this, this);
        radiusKm = getIntent().getDoubleExtra(EXTRA_RADIUS, 3);

        filterLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult r) {
                        if (r.getResultCode() == RESULT_OK && r.getData() != null) {
                            JobFilter f = (JobFilter) r.getData().getSerializableExtra(FilterActivity.EXTRA_FILTER);
                            if (f != null && f.getRadiusKm() > 0) radiusKm = Math.min(f.getRadiusKm(), MAX_RADIUS_KM);
                            showAll();
                        }
                    }
                });

        lvNearby = findViewById(R.id.lvNearby);
        progress = findViewById(R.id.progress);
        tvSearchSummary = findViewById(R.id.tvSearchSummary);

        View header = LayoutInflater.from(this).inflate(R.layout.header_nearby, lvNearby, false);
        tvGpsStatus = header.findViewById(R.id.tvGpsStatus);
        tvCenter = header.findViewById(R.id.tvCenter);
        tvRadiusSelected = header.findViewById(R.id.tvRadiusSelected);
        layoutRadius = header.findViewById(R.id.layoutRadius);
        layoutSort = header.findViewById(R.id.layoutSort);
        lvNearby.addHeaderView(header, null, false);

        View footer = LayoutInflater.from(this).inflate(R.layout.footer_map_banner, lvNearby, false);
        footer.findViewById(R.id.btnOpenMap).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        lvNearby.addFooterView(footer, null, false);

        adapter = new NearbyAdapter(this, this);
        lvNearby.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnFilter).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(NearbyActivity.this, FilterActivity.class);
                intent.putExtra(FilterActivity.EXTRA_FILTER, new JobFilter());
                intent.putExtra(FilterActivity.EXTRA_LAT, lat);
                intent.putExtra(FilterActivity.EXTRA_LNG, lng);
                filterLauncher.launch(intent);
            }
        });
        header.findViewById(R.id.btnChangeLocation).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Toast.makeText(NearbyActivity.this, "Đổi tâm quét là tính năng mở rộng", Toast.LENGTH_SHORT).show();
            }
        });
        buildSortChips();

        progress.setVisibility(View.VISIBLE);
        locationRequester.request(new LocationHelper.Listener() {
            @Override
            public void onLocation(double la, double ln, boolean gps) {
                lat = la;
                lng = ln;
                fromGps = gps;
                tvGpsStatus.setText(gps ? "GPS Chuẩn xác" : "Vị trí mặc định");
                tvCenter.setText(gps ? "Vị trí hiện tại" : LocationHelper.DEFAULT_LABEL);
                load();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) adapter.setSavedIds(db.getFavoriteIds());
    }

    private void load() {
        repository.nearby(lat, lng, MAX_RADIUS_KM, 0, new JobRepository.Callback<PageResponse<Job>>() {
            @Override
            public void onSuccess(PageResponse<Job> data) {
                progress.setVisibility(View.GONE);
                allJobs = data.getItems();
                showAll();
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                Toast.makeText(NearbyActivity.this, R.string.jm_error_network, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Chip bán kính (kèm số việc), sắp xếp rồi cập nhật danh sách theo bán kính đang chọn. */
    private void showAll() {
        layoutRadius.removeAllViews();
        for (final double r : RADII) {
            int count = 0;
            for (Job j : allJobs) if (j.getDistanceKm() <= r) count++;
            TextView chip = ChipUtils.selectableChip(layoutRadius, ((int) r) + " km (" + count + ")",
                    String.valueOf((int) r), r == radiusKm, false, new Runnable() {
                        @Override public void run() {
                            radiusKm = Double.parseDouble(ChipUtils.selectedKey(layoutRadius, "3"));
                            showList();
                        }
                    });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ChipUtils.dp(this, 8);
            chip.setLayoutParams(lp);
        }
        showList();
    }

    private void showList() {
        tvRadiusSelected.setText("Đang chọn: " + ((int) radiusKm) + " km");
        tvSearchSummary.setText((fromGps ? "Vị trí hiện tại" : LocationHelper.DEFAULT_LABEL)
                + " (Bán kính " + ((int) radiusKm) + " km)");

        List<Job> list = new ArrayList<>();
        for (Job j : allJobs) if (j.getDistanceKm() <= radiusKm) list.add(j);
        // Nhóm theo khoảng cách luôn gần → xa; chip sắp xếp quyết định thứ tự trong mỗi nhóm
        Collections.sort(list, new Comparator<Job>() {
            @Override
            public int compare(Job a, Job b) {
                int bucketA = bucket(a.getDistanceKm());
                int bucketB = bucket(b.getDistanceKm());
                if (bucketA != bucketB) return bucketA - bucketB;
                if ("SALARY".equals(sortKey)) return Double.compare(b.getSalaryMax(), a.getSalaryMax());
                if ("NEWEST".equals(sortKey)) return b.getPostedAt().compareTo(a.getPostedAt());
                return Double.compare(a.getDistanceKm(), b.getDistanceKm());
            }
        });
        adapter.setJobs(list);
        adapter.setSavedIds(db.getFavoriteIds());
    }

    private static int bucket(double km) {
        if (km < 1) return 0;
        if (km < 3) return 1;
        if (km < 5) return 2;
        return 3;
    }

    private void buildSortChips() {
        String[][] chips = {{"Gần nhất", "NEAR"}, {"Lương cao nhất", "SALARY"}, {"Mới đăng", "NEWEST"}};
        for (int i = 0; i < chips.length; i++) {
            TextView chip = ChipUtils.selectableChip(layoutSort, chips[i][0], chips[i][1], i == 0, false, new Runnable() {
                @Override public void run() {
                    sortKey = ChipUtils.selectedKey(layoutSort, "NEAR");
                    showList();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ChipUtils.dp(this, 6);
            chip.setLayoutParams(lp);
        }
    }

    // ---- JobAdapter.Listener ----
    @Override public void onItemClick(Job job) { Navigator.openDetail(this, job); }

    @Override
    public void onBookmarkClick(Job job) {
        db.toggleFavorite(job);
        adapter.setSavedIds(db.getFavoriteIds());
    }

    /** Ở chế độ NEARBY: nút chính là "Ứng tuyển ngay", nút phụ là "Chỉ đường". */
    @Override public void onPrimaryClick(Job job) { Navigator.openApply(this, job); }

    @Override public void onSecondaryClick(Job job) { Navigator.openDirections(this, job); }
}
