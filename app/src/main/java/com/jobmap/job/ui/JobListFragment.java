package com.jobmap.job.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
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

import java.util.List;

/**
 * Tab "Tìm việc": kết quả tìm kiếm/lọc bằng ListView, phân trang khi cuộn gần cuối (OnScrollListener).
 * Nhận JobFilter qua arguments (Bundle + Serializable).
 */
public class JobListFragment extends Fragment implements JobAdapter.Listener {
    private static final String ARG_FILTER = "filter";

    private final JobRepository repository = new JobRepository();
    private FavoriteDbHelper db;
    private JobAdapter adapter;
    private LocationRequester locationRequester;
    private ActivityResultLauncher<Intent> searchLauncher;
    private ActivityResultLauncher<Intent> filterLauncher;

    private ListView lvJobs;
    private View footer;
    private ProgressBar progress;
    private TextView tvCount, tvQuery, tvAreaChip, tvEmpty, tvFilterBadge;
    private ViewGroup layoutSummaryChips;

    private JobFilter filter = new JobFilter();
    private double lat = LocationHelper.DEFAULT_LAT;
    private double lng = LocationHelper.DEFAULT_LNG;
    private int page = 0;
    private boolean loading = false;
    private boolean hasMore = true;

    /**
     * Mỗi lần lọc mới tăng số này lên; kết quả của lần tải cũ (requestId khác) bị bỏ,
     * tránh việc kết quả cũ về sau ghi đè kết quả lọc mới.
     */
    private int requestId = 0;

    public static JobListFragment newInstance(JobFilter filter) {
        JobListFragment f = new JobListFragment();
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
            filter = (JobFilter) getArguments().getSerializable(ARG_FILTER);
        }
        searchLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult r) {
                        if (r.getResultCode() == Activity.RESULT_OK && r.getData() != null) {
                            JobFilter f = (JobFilter) r.getData().getSerializableExtra(SearchSuggestActivity.EXTRA_FILTER);
                            if (f != null) applyFilter(f);
                        }
                    }
                });
        filterLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult r) {
                        if (r.getResultCode() == Activity.RESULT_OK && r.getData() != null) {
                            JobFilter f = (JobFilter) r.getData().getSerializableExtra(FilterActivity.EXTRA_FILTER);
                            if (f != null) applyFilter(f);
                        }
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        View root = inflater.inflate(R.layout.fragment_job_list, container, false);
        lvJobs = root.findViewById(R.id.lvJobs);
        progress = root.findViewById(R.id.progress);
        tvCount = root.findViewById(R.id.tvCount);
        tvQuery = root.findViewById(R.id.tvQuery);
        tvAreaChip = root.findViewById(R.id.tvAreaChip);
        tvEmpty = root.findViewById(R.id.tvEmpty);
        tvFilterBadge = root.findViewById(R.id.tvFilterBadge);
        layoutSummaryChips = root.findViewById(R.id.layoutSummaryChips);

        footer = inflater.inflate(R.layout.footer_loading, lvJobs, false);
        lvJobs.addFooterView(footer, null, false);
        footer.setVisibility(View.GONE);

        adapter = new JobAdapter(requireContext(), JobAdapter.Mode.RESULT, this);
        lvJobs.setAdapter(adapter);
        // Phân trang: khi cuộn gần cuối thì tải trang kế tiếp
        lvJobs.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView view, int scrollState) { }

            @Override
            public void onScroll(AbsListView view, int first, int visible, int total) {
                if (!loading && hasMore && total > 0 && first + visible >= total - 2) loadPage(page + 1);
            }
        });

        root.findViewById(R.id.layoutSearch).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { searchLauncher.launch(new Intent(requireContext(), SearchSuggestActivity.class)); }
        });
        root.findViewById(R.id.btnFilter).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(requireContext(), FilterActivity.class);
                intent.putExtra(FilterActivity.EXTRA_FILTER, filter);
                intent.putExtra(FilterActivity.EXTRA_LAT, lat);
                intent.putExtra(FilterActivity.EXTRA_LNG, lng);
                filterLauncher.launch(intent);
            }
        });
        root.findViewById(R.id.btnModeMap).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ((HostNavigator) requireActivity()).showMap(filter); }
        });
        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        showSummary();
        locationRequester.request(new LocationHelper.Listener() {
            @Override
            public void onLocation(double la, double ln, boolean fromGps) {
                lat = la;
                lng = ln;
                loadPage(0);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) adapter.setSavedIds(db.getFavoriteIds());
    }

    private void applyFilter(JobFilter f) {
        filter = f;
        requestId++;       // hủy kết quả của lần tải đang chạy dở (nếu có)
        loading = false;   // cho phép tải ngay với bộ lọc mới
        hasMore = true;
        showSummary();
        loadPage(0);
    }

    /** Hiện từ khóa, huy hiệu số điều kiện và dãy chip tóm tắt bộ lọc. */
    private void showSummary() {
        tvQuery.setText(filter.getKeyword().isEmpty() ? "Tất cả việc làm" : filter.getKeyword());
        tvAreaChip.setText(filter.getArea().isEmpty() ? "" : "  " + filter.getArea());
        int n = filter.activeCount();
        tvFilterBadge.setText(String.valueOf(n));
        tvFilterBadge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);

        layoutSummaryChips.removeAllViews();
        for (String label : filter.summaryLabels()) {
            TextView chip = new TextView(requireContext(), null, 0, R.style.JM_Chip_Filter);
            chip.setText(label);
            chip.setSelected(true);
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ChipUtils.dp(requireContext(), 8);
            chip.setLayoutParams(lp);
            layoutSummaryChips.addView(chip);
        }
    }

    private void loadPage(final int pageToLoad) {
        if (loading) return;
        loading = true;
        final int myRequestId = requestId;
        if (pageToLoad == 0) {
            progress.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        } else {
            footer.setVisibility(View.VISIBLE);
        }
        repository.search(filter, lat, lng, true, pageToLoad, new JobRepository.Callback<PageResponse<Job>>() {
            @Override
            public void onSuccess(PageResponse<Job> data) {
                if (!isAdded()) return;
                if (myRequestId != requestId) return;   // kết quả cũ, bộ lọc đã đổi
                loading = false;
                progress.setVisibility(View.GONE);
                footer.setVisibility(View.GONE);
                page = pageToLoad;
                hasMore = data.hasMore();
                List<Job> items = data.getItems();
                if (pageToLoad == 0) adapter.setJobs(items); else adapter.addJobs(items);
                adapter.setSavedIds(db.getFavoriteIds());
                tvCount.setText("Tìm thấy " + data.getTotalItems() + " việc làm");
                tvEmpty.setVisibility(adapter.getCount() == 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                if (myRequestId != requestId) return;
                loading = false;
                progress.setVisibility(View.GONE);
                footer.setVisibility(View.GONE);
                Toast.makeText(requireContext(), R.string.jm_error_network, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ---- JobAdapter.Listener ----
    @Override public void onItemClick(Job job) { Navigator.openDetail(requireContext(), job); }

    @Override
    public void onBookmarkClick(Job job) {
        db.toggleFavorite(job);
        adapter.setSavedIds(db.getFavoriteIds());
    }

    @Override public void onPrimaryClick(Job job) { Navigator.openApply(requireContext(), job); }

    @Override public void onSecondaryClick(Job job) { Navigator.openDetail(requireContext(), job); }
}