package com.jobmap.map;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.jobmap.R;
import com.jobmap.favorite.FavoriteDbHelper;
import com.jobmap.job.JobFormat;
import com.jobmap.job.Navigator;
import com.jobmap.job.data.JobRepository;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;
import com.jobmap.job.ui.FilterActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Tab "Bản đồ": hiện các việc làm trong bán kính quanh vị trí hiện tại bằng marker dạng nhãn lương
 * ("25 Tr"), vòng tròn bán kính quét, thẻ việc làm đang chọn ở dưới.
 * Cần API key Google Maps trong AndroidManifest (xem HUONG_DAN_TICH_HOP.md).
 */
public class MapJobsFragment extends Fragment implements OnMapReadyCallback {
    private static final String ARG_FILTER = "filter";
    private static final double[] RADII = {1, 3, 5, 10};
    private static final String IT_INDUSTRY = "Công nghệ thông tin";

    private final JobRepository repository = new JobRepository();
    private FavoriteDbHelper db;
    private LocationRequester locationRequester;
    private ActivityResultLauncher<Intent> filterLauncher;

    private GoogleMap map;
    private View root, cardJob;
    private TextView tvMapLocation, tvMapSummary, chipRadius, chipIndustry, tvSwipeHint;
    private TextView tvLogo, tvCompany, tvTitle, tvSalary, tvMode, tvDistance;
    private ImageView btnBookmark;

    private JobFilter filter = new JobFilter();
    private double lat = LocationHelper.DEFAULT_LAT;
    private double lng = LocationHelper.DEFAULT_LNG;
    private boolean fromGps = false;
    private double radiusKm = 3;
    private List<Job> jobs = new ArrayList<>();
    private Job selected;
    private Marker selectedMarker;

    public static MapJobsFragment newInstance(JobFilter filter) {
        MapJobsFragment f = new MapJobsFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_FILTER, filter == null ? new JobFilter() : filter);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new FavoriteDbHelper(requireContext());
        locationRequester = new LocationRequester(this, requireContext());
        if (getArguments() != null && getArguments().getSerializable(ARG_FILTER) != null) {
            filter = ((JobFilter) getArguments().getSerializable(ARG_FILTER)).copy();
            if (filter.getRadiusKm() > 0) radiusKm = Math.min(filter.getRadiusKm(), 10);
        }
        filterLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult r) {
                        if (r.getResultCode() == Activity.RESULT_OK && r.getData() != null) {
                            JobFilter f = (JobFilter) r.getData().getSerializableExtra(FilterActivity.EXTRA_FILTER);
                            if (f != null) {
                                filter = f;
                                if (f.getRadiusKm() > 0) radiusKm = Math.min(f.getRadiusKm(), 10);
                                loadJobs();
                            }
                        }
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        root = inflater.inflate(R.layout.fragment_map_jobs, container, false);
        tvMapLocation = root.findViewById(R.id.tvMapLocation);
        tvMapSummary = root.findViewById(R.id.tvMapSummary);
        chipRadius = root.findViewById(R.id.chipRadius);
        chipIndustry = root.findViewById(R.id.chipIndustry);
        cardJob = root.findViewById(R.id.cardJob);
        tvSwipeHint = root.findViewById(R.id.tvSwipeHint);
        tvLogo = root.findViewById(R.id.tvLogo);
        tvCompany = root.findViewById(R.id.tvCompany);
        tvTitle = root.findViewById(R.id.tvTitle);
        tvSalary = root.findViewById(R.id.tvSalary);
        tvMode = root.findViewById(R.id.tvMode);
        tvDistance = root.findViewById(R.id.tvDistance);
        btnBookmark = root.findViewById(R.id.btnBookmark);
        tvMapLocation.setText(LocationHelper.DEFAULT_LABEL);
        chipIndustry.setSelected(filter.getIndustries().contains(IT_INDUSTRY));
        showRadiusChip();
        bindControls();

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);
        return root;
    }

    private void bindControls() {
        chipRadius.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int idx = 0;
                for (int i = 0; i < RADII.length; i++) if (RADII[i] == radiusKm) idx = i;
                radiusKm = RADII[(idx + 1) % RADII.length];
                showRadiusChip();
                loadJobs();
            }
        });
        chipIndustry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = !filter.getIndustries().contains(IT_INDUSTRY);
                filter.getIndustries().clear();
                if (on) filter.getIndustries().add(IT_INDUSTRY);
                chipIndustry.setSelected(on);
                loadJobs();
            }
        });
        root.findViewById(R.id.btnMapFilter).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(requireContext(), FilterActivity.class);
                intent.putExtra(FilterActivity.EXTRA_FILTER, filter);
                intent.putExtra(FilterActivity.EXTRA_LAT, lat);
                intent.putExtra(FilterActivity.EXTRA_LNG, lng);
                filterLauncher.launch(intent);
            }
        });
        root.findViewById(R.id.btnLayers).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (map == null) return;
                map.setMapType(map.getMapType() == GoogleMap.MAP_TYPE_NORMAL
                        ? GoogleMap.MAP_TYPE_HYBRID : GoogleMap.MAP_TYPE_NORMAL);
            }
        });
        root.findViewById(R.id.btnZoomIn).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (map != null) map.animateCamera(CameraUpdateFactory.zoomIn()); }
        });
        root.findViewById(R.id.btnZoomOut).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (map != null) map.animateCamera(CameraUpdateFactory.zoomOut()); }
        });
        root.findViewById(R.id.btnMyLocation).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (map != null) map.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lat, lng), 14f));
            }
        });
        tvSwipeHint.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(requireContext(), NearbyActivity.class);
                intent.putExtra(NearbyActivity.EXTRA_RADIUS, radiusKm);
                startActivity(intent);
            }
        });
        root.findViewById(R.id.btnDetail).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (selected != null) Navigator.openDetail(requireContext(), selected); }
        });
        View.OnClickListener directions = new View.OnClickListener() {
            @Override public void onClick(View v) { if (selected != null) Navigator.openDirections(requireContext(), selected); }
        };
        root.findViewById(R.id.btnDirections).setOnClickListener(directions);
        root.findViewById(R.id.btnRoute).setOnClickListener(directions);
        btnBookmark.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (selected == null) return;
                db.toggleFavorite(selected);
                showBookmark();
            }
        });
    }

    private void showRadiusChip() {
        chipRadius.setText("Bán kính: " + ((int) radiusKm) + " km");
    }

    @SuppressLint("MissingPermission")
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        map.getUiSettings().setZoomControlsEnabled(false);
        map.getUiSettings().setMyLocationButtonEnabled(false);
        map.setOnMarkerClickListener(new GoogleMap.OnMarkerClickListener() {
            @Override
            public boolean onMarkerClick(@NonNull Marker marker) {
                Object tag = marker.getTag();
                if (tag instanceof Job) select((Job) tag, marker);
                return true;
            }
        });
        locationRequester.request(new LocationHelper.Listener() {
            @SuppressLint("MissingPermission")
            @Override
            public void onLocation(double la, double ln, boolean gps) {
                lat = la;
                lng = ln;
                fromGps = gps;
                if (LocationHelper.hasPermission(requireContext())) map.setMyLocationEnabled(true);
                if (!gps) Toast.makeText(requireContext(), R.string.jm_permission_denied, Toast.LENGTH_SHORT).show();
                tvMapLocation.setText(gps ? "Vị trí hiện tại" : LocationHelper.DEFAULT_LABEL);
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lat, lng), 13.5f));
                loadJobs();
            }
        });
    }

    /** Tải việc trong bán kính (tối đa 50 việc) rồi vẽ marker. */
    private void loadJobs() {
        if (map == null) return;
        JobFilter f = filter.copy();
        f.setRadiusKm(radiusKm);
        f.setSortBy(JobFilter.SORT_DISTANCE);
        repository.search(f, lat, lng, true, 0, 50, new JobRepository.Callback<PageResponse<Job>>() {
            @Override
            public void onSuccess(PageResponse<Job> data) {
                if (!isAdded() || map == null) return;
                jobs = data.getItems();
                drawMap();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), R.string.jm_error_network, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void drawMap() {
        map.clear();
        selectedMarker = null;
        selected = null;
        map.addCircle(new CircleOptions()
                .center(new LatLng(lat, lng))
                .radius(radiusKm * 1000)
                .strokeColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.jm_primary))
                .strokeWidth(2f)
                .fillColor(0x1F1A56DB));
        Marker first = null;
        for (Job job : jobs) {
            Marker m = map.addMarker(new MarkerOptions()
                    .position(new LatLng(job.getLat(), job.getLng()))
                    .icon(markerIcon(job, false)));
            if (m != null) {
                m.setTag(job);
                if (first == null) first = m;
            }
        }
        tvMapSummary.setText("Bán kính " + ((int) radiusKm) + " km • " + jobs.size() + " việc làm");
        tvSwipeHint.setText("Vuốt lên để xem " + jobs.size() + " việc làm trong khu vực");
        if (first != null) select((Job) first.getTag(), first);
        else cardJob.setVisibility(View.GONE);
    }

    private void select(Job job, Marker marker) {
        if (selectedMarker != null && selectedMarker.getTag() instanceof Job) {
            selectedMarker.setIcon(markerIcon((Job) selectedMarker.getTag(), false));
        }
        selected = job;
        selectedMarker = marker;
        marker.setIcon(markerIcon(job, true));
        map.animateCamera(CameraUpdateFactory.newLatLng(marker.getPosition()));

        cardJob.setVisibility(View.VISIBLE);
        tvLogo.setText(JobFormat.initial(job.getCompanyName()));
        tvCompany.setText(job.getCompanyName());
        tvTitle.setText(job.getTitle());
        tvSalary.setText(JobFormat.salaryPerMonth(job));
        tvMode.setText(JobFormat.workMode(job.getWorkMode()));
        tvDistance.setText(job.getDistanceKm() < 0 ? job.getAddress()
                : JobFormat.distanceFromYou(job.getDistanceKm()) + " (" + JobFormat.travelTime(job.getDistanceKm()) + " đi xe máy)\n" + job.getAddress());
        showBookmark();
    }

    private void showBookmark() {
        boolean saved = selected != null && db.isFavorite(selected.getId());
        btnBookmark.setImageResource(saved ? R.drawable.jm_ic_bookmark_filled : R.drawable.jm_ic_bookmark);
        btnBookmark.setColorFilter(androidx.core.content.ContextCompat.getColor(requireContext(), saved ? R.color.jm_primary : R.color.jm_text_secondary));
    }

    /** Vẽ nhãn lương thành bitmap để làm biểu tượng marker (xanh khi được chọn). */
    private BitmapDescriptor markerIcon(Job job, boolean isSelected) {
        TextView tv = (TextView) LayoutInflater.from(requireContext()).inflate(R.layout.view_marker_salary, null);
        tv.setText(JobFormat.salaryShort(job));
        if (isSelected) {
            tv.setBackgroundResource(R.drawable.jm_bg_marker_selected);
            tv.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.jm_white));
        }
        tv.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        tv.layout(0, 0, tv.getMeasuredWidth(), tv.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(tv.getMeasuredWidth(), tv.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        tv.draw(new Canvas(bitmap));
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    @Override
    public void onResume() {
        super.onResume();
        showBookmark();
    }
}
