
package com.jobmap.job.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jobmap.R;
import com.jobmap.favorite.FavoriteDbHelper;
import com.jobmap.job.Navigator;
import com.jobmap.job.adapter.JobAdapter;
import com.jobmap.job.data.JobRepository;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;
import com.jobmap.map.LocationHelper;
import com.jobmap.map.LocationRequester;
import java.util.Set;

import java.util.List;

/**
 * Tab Trang chủ:
 * - Chào người dùng
 * - Tìm kiếm
 * - Ngành nghề nổi bật
 * - Live Radar
 * - Gợi ý AI
 * - Danh sách việc làm mới
 */
public class HomeFragment extends Fragment implements JobAdapter.Listener {

    private static final int AI_LIMIT = 2;

    private static final String[][] CATEGORIES = {
            {"Công nghệ thông tin", "Công nghệ thông tin"},
            {"Marketing", "Marketing"},
            {"Thiết kế UI/UX", "Thiết kế UI/UX"},
            {"Kinh doanh", "Kinh doanh"}
    };

    private final JobRepository repository = new JobRepository();
    private final JobFilter filter = new JobFilter();

    private FavoriteDbHelper db;
    private JobAdapter adapter;
    private JobAdapter aiAdapter;
    private LocationRequester locationRequester;

    private ActivityResultLauncher<Intent> searchLauncher;
    private ActivityResultLauncher<Intent> filterLauncher;

    private ListView lvHome;
    private ProgressBar progress;

    private LinearLayout layoutAiJobs;
    private LinearLayout layoutSortChips;

    private TextView tvLocation;
    private TextView tvRadarTitle;
    private TextView tvRadarDesc;

    private double lat = LocationHelper.DEFAULT_LAT;
    private double lng = LocationHelper.DEFAULT_LNG;

    private boolean hasGps = false;

    // =========================
    // ON CREATE
    // =========================

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new FavoriteDbHelper(requireContext());

        locationRequester = new LocationRequester(
                this,
                requireContext()
        );

        searchLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {

                        if (result.getResultCode() == Activity.RESULT_OK
                                && result.getData() != null) {

                            JobFilter f = (JobFilter) result.getData()
                                    .getSerializableExtra(
                                            SearchSuggestActivity.EXTRA_FILTER
                                    );

                            boolean openMap = result.getData()
                                    .getBooleanExtra(
                                            SearchSuggestActivity.EXTRA_OPEN_MAP,
                                            false
                                    );

                            if (f == null || !isAdded()) {
                                return;
                            }

                            if (openMap) {
                                host().showMap(f);
                            } else {
                                host().showJobList(f);
                            }
                        }
                    }
                }
        );

        filterLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {

                        if (result.getResultCode() == Activity.RESULT_OK
                                && result.getData() != null) {

                            JobFilter f = (JobFilter) result.getData()
                                    .getSerializableExtra(
                                            FilterActivity.EXTRA_FILTER
                                    );

                            if (f != null && isAdded()) {
                                host().showJobList(f);
                            }
                        }
                    }
                }
        );
    }

    // =========================
    // CREATE VIEW
    // =========================

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle state
    ) {

        View root = inflater.inflate(
                R.layout.fragment_home,
                container,
                false
        );

        lvHome = root.findViewById(R.id.lvHome);
        progress = root.findViewById(R.id.progressHome);

        View header = inflater.inflate(
                R.layout.header_home,
                lvHome,
                false
        );

        lvHome.addHeaderView(header, null, false);

        bindHeader(header, inflater);

        adapter = new JobAdapter(
                requireContext(),
                JobAdapter.Mode.HOME,
                this
        );

        aiAdapter = new JobAdapter(
                requireContext(),
                JobAdapter.Mode.HOME,
                this
        );

        lvHome.setAdapter(adapter);

        return root;
    }

    // =========================
    // BIND HEADER
    // =========================

    private void bindHeader(View header, LayoutInflater inflater) {

        TextView tvAvatar = header.findViewById(R.id.tvAvatar);
        TextView tvGreeting = header.findViewById(R.id.tvGreeting);

        tvLocation = header.findViewById(R.id.tvLocation);
        tvRadarTitle = header.findViewById(R.id.tvRadarTitle);
        tvRadarDesc = header.findViewById(R.id.tvRadarDesc);

        layoutAiJobs = header.findViewById(R.id.layoutAiJobs);
        layoutSortChips = header.findViewById(R.id.layoutSortChips);

        // Lấy tên người dùng từ SharedPreferences

        SharedPreferences sp = requireContext()
                .getSharedPreferences(
                        "JobMapSession",
                        Context.MODE_PRIVATE
                );

        String name = sp.getString("fullName", "bạn");

        tvAvatar.setText(
                name.isEmpty()
                        ? "?"
                        : name.substring(0, 1).toUpperCase()
        );

        tvGreeting.setText("Xin chào, " + name + " !");

        tvLocation.setText(LocationHelper.DEFAULT_LABEL);

        tvRadarTitle.setText("350+ việc làm quanh bạn");

        tvRadarDesc.setText(
                "Bán kính 5km quanh "
                        + LocationHelper.DEFAULT_LABEL
                        + "."
        );

        // Tìm kiếm

        header.findViewById(R.id.layoutSearch)
                .setOnClickListener(v -> {

                    if (!isAdded()) return;

                    searchLauncher.launch(
                            new Intent(
                                    requireContext(),
                                    SearchSuggestActivity.class
                            )
                    );
                });

        // Bộ lọc

        header.findViewById(R.id.btnFilter)
                .setOnClickListener(v -> {

                    if (!isAdded()) return;

                    Intent intent = new Intent(
                            requireContext(),
                            FilterActivity.class
                    );

                    intent.putExtra(
                            FilterActivity.EXTRA_FILTER,
                            new JobFilter()
                    );

                    filterLauncher.launch(intent);
                });

        // Thông báo

        header.findViewById(R.id.btnBell)
                .setOnClickListener(v -> {

                    if (!isAdded()) return;

                    Toast.makeText(
                            requireContext(),
                            "Thông báo do module Thông báo (TV4) phụ trách",
                            Toast.LENGTH_SHORT
                    ).show();
                });

        // Mở bản đồ

        header.findViewById(R.id.btnOpenMap)
                .setOnClickListener(v -> {

                    if (!isAdded()) return;

                    host().showMap(null);
                });

        // Xem tất cả

        View.OnClickListener seeAll = v -> {

            if (!isAdded()) return;

            host().showJobList(new JobFilter());
        };

        header.findViewById(R.id.tvViewAll)
                .setOnClickListener(seeAll);

        header.findViewById(R.id.tvAllCategories)
                .setOnClickListener(seeAll);

        bindCategories(
                header.findViewById(R.id.layoutCategories),
                inflater
        );

        bindSortChips();
    }

    // =========================
    // CATEGORIES
    // =========================

    private void bindCategories(
            LinearLayout container,
            LayoutInflater inflater
    ) {

        for (final String[] c : CATEGORIES) {

            TextView card = new TextView(requireContext());

            card.setText(c[0]);
            card.setTextSize(12);

            card.setGravity(android.view.Gravity.CENTER);

            card.setTextColor(
                    androidx.core.content.ContextCompat.getColor(
                            requireContext(),
                            R.color.jm_text_primary
                    )
            );

            card.setBackgroundResource(R.drawable.jm_bg_card);

            card.setCompoundDrawablesWithIntrinsicBounds(
                    0,
                    R.drawable.jm_ic_work,
                    0,
                    0
            );

            card.setCompoundDrawablePadding(
                    ChipUtils.dp(requireContext(), 6)
            );

            card.setPadding(
                    ChipUtils.dp(requireContext(), 8),
                    ChipUtils.dp(requireContext(), 12),
                    ChipUtils.dp(requireContext(), 8),
                    ChipUtils.dp(requireContext(), 12)
            );

            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ChipUtils.dp(requireContext(), 92),
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            lp.rightMargin = ChipUtils.dp(requireContext(), 8);

            card.setLayoutParams(lp);

            card.setOnClickListener(v -> {

                if (!isAdded()) return;

                JobFilter f = new JobFilter();

                f.getIndustries().add(c[1]);

                host().showJobList(f);
            });

            container.addView(card);
        }
    }

    // =========================
    // SORT CHIPS
    // =========================

    private void bindSortChips() {

        final Runnable onChange = () -> {
            applySortChips();
            loadNewJobs();
        };

        String[][] chips = {
                {"Gần tôi nhất", "NEAR"},
                {"Lương cao", "SALARY"},
                {"Không yêu cầu kinh nghiệm", "NO_EXP"},
                {"Đi làm ngay", "NEWEST"}
        };

        for (int i = 0; i < chips.length; i++) {

            android.widget.TextView chip =
                    ChipUtils.selectableChip(
                            layoutSortChips,
                            chips[i][0],
                            chips[i][1],
                            i == 0,
                            false,
                            onChange
                    );

            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            lp.rightMargin = ChipUtils.dp(requireContext(), 8);

            chip.setLayoutParams(lp);
        }

        applySortChips();
    }

    private void applySortChips() {

        if (!isAdded() || layoutSortChips == null) {
            return;
        }

        String key = ChipUtils.selectedKey(
                layoutSortChips,
                "NEAR"
        );

        filter.getExperiences().clear();

        switch (key) {

            case "SALARY":
                filter.setSortBy(JobFilter.SORT_SALARY);
                break;

            case "NO_EXP":
                filter.setSortBy(JobFilter.SORT_NEWEST);
                filter.getExperiences().add("NONE");
                break;

            case "NEWEST":
                filter.setSortBy(JobFilter.SORT_NEWEST);
                break;

            default:
                filter.setSortBy(JobFilter.SORT_DISTANCE);
                break;
        }
    }

    // =========================
    // VIEW CREATED - LOCATION
    // =========================

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {

        super.onViewCreated(view, savedInstanceState);

        locationRequester.request(new LocationHelper.Listener() {

            @Override
            public void onLocation(
                    double la,
                    double ln,
                    boolean fromGps
            ) {

                // FIX CRASH:
                // Bỏ qua callback nếu Fragment đã bị detach
                // hoặc View đã bị hủy.

                if (!isAdded() || getView() == null) {
                    return;
                }

                lat = la;
                lng = ln;
                hasGps = fromGps;

                if (!fromGps) {

                    Toast.makeText(
                            requireContext(),
                            R.string.jm_permission_denied,
                            Toast.LENGTH_SHORT
                    ).show();

                } else if (tvLocation != null) {

                    tvLocation.setText("Vị trí hiện tại");
                }

                loadAll();
            }
        });
    }

    // =========================
    // RESUME
    // =========================

    @Override
    public void onResume() {

        super.onResume();

        if (!isAdded() || db == null) {
            return;
        }

        if (adapter != null) {
            adapter.setSavedIds(db.getFavoriteIds());
        }

        if (aiAdapter != null) {
            aiAdapter.setSavedIds(db.getFavoriteIds());
        }
    }

    // =========================
    // LOAD DATA
    // =========================

    private void loadAll() {

        if (!isAdded() || getView() == null) {
            return;
        }

        loadAi();
        loadNewJobs();
    }

    // =========================
    // AI RECOMMENDATIONS
    // =========================

    private void loadAi() {

        // FIX CRASH:
        // Không sử dụng requireContext() khi Fragment detached.

        if (!isAdded()
                || getView() == null
                || aiAdapter == null
                || layoutAiJobs == null) {
            return;
        }

        long userId = requireContext()
                .getSharedPreferences(
                        "JobMapSession",
                        Context.MODE_PRIVATE
                )
                .getLong("userId", 1);

        repository.recommendations(
                userId,
                lat,
                lng,
                AI_LIMIT,
                new JobRepository.Callback<List<Job>>() {

                    @Override
                    public void onSuccess(List<Job> data) {

                        // Callback có thể trả về sau khi Fragment bị hủy.

                        if (!isAdded()
                                || getView() == null
                                || aiAdapter == null
                                || layoutAiJobs == null
                                || db == null) {
                            return;
                        }

                        aiAdapter.setJobs(data);

                        aiAdapter.setSavedIds(
                                db.getFavoriteIds()
                        );

                        layoutAiJobs.removeAllViews();

                        for (int i = 0;
                             i < aiAdapter.getCount();
                             i++) {

                            layoutAiJobs.addView(
                                    aiAdapter.getView(
                                            i,
                                            null,
                                            layoutAiJobs
                                    )
                            );
                        }
                    }

                    @Override
                    public void onError(String message) {

                        // Mục gợi ý AI có thể trống.
                        // Không báo lỗi cho người dùng.
                    }
                }
        );
    }

    // =========================
    // NEW JOBS
    // =========================

    private void loadNewJobs() {

        if (!isAdded()
                || getView() == null
                || progress == null
                || adapter == null) {
            return;
        }

        progress.setVisibility(View.VISIBLE);

        repository.search(
                filter,
                lat,
                lng,
                true,
                0,
                new JobRepository.Callback<PageResponse<Job>>() {

                    @Override
                    public void onSuccess(PageResponse<Job> data) {

                        if (!isAdded()
                                || getView() == null
                                || progress == null
                                || adapter == null
                                || db == null) {
                            return;
                        }

                        progress.setVisibility(View.GONE);

                        adapter.setJobs(data.getItems());

                        adapter.setSavedIds(
                                db.getFavoriteIds()
                        );
                    }

                    @Override
                    public void onError(String message) {

                        if (!isAdded()
                                || getView() == null
                                || progress == null) {
                            return;
                        }

                        progress.setVisibility(View.GONE);

                        Toast.makeText(
                                requireContext(),
                                R.string.jm_error_network,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    // =========================
    // HOST NAVIGATOR
    // =========================

    private HostNavigator host() {
        return (HostNavigator) requireActivity();
    }

    // =========================
    // JOB ADAPTER LISTENER
    // =========================

    @Override
    public void onItemClick(Job job) {

        if (!isAdded()) return;

        Navigator.openDetail(
                requireContext(),
                job
        );
    }

    @Override
    public void onBookmarkClick(Job job) {

        if (!isAdded()
                || db == null
                || adapter == null
                || aiAdapter == null
                || layoutAiJobs == null
                || getView() == null) {
            return;
        }

        db.toggleFavorite(job);

        Set<Long> savedIds = db.getFavoriteIds();

        adapter.setSavedIds(savedIds);
        aiAdapter.setSavedIds(savedIds);

        layoutAiJobs.removeAllViews();

        for (int i = 0; i < aiAdapter.getCount(); i++) {

            layoutAiJobs.addView(
                    aiAdapter.getView(
                            i,
                            null,
                            layoutAiJobs
                    )
            );
        }
    }

    @Override
    public void onPrimaryClick(Job job) {

        if (!isAdded()) return;

        Navigator.openApply(
                requireContext(),
                job
        );
    }

    @Override
    public void onSecondaryClick(Job job) {

        if (!isAdded()) return;

        Navigator.openDetail(
                requireContext(),
                job
        );
    }
}
