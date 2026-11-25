package com.jobmap.favorite;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jobmap.R;
import com.jobmap.core.util.GeoUtils;
import com.jobmap.job.Navigator;
import com.jobmap.job.adapter.JobAdapter;
import com.jobmap.job.model.Job;
import com.jobmap.job.ui.ChipUtils;
import com.jobmap.map.LocationHelper;
import com.jobmap.map.LocationRequester;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tab "Đã lưu": đọc danh sách việc đã lưu từ SQLite (FavoriteDbHelper) và hiện bằng ListView.
 * Bỏ lưu = xóa bản ghi khỏi SQLite và cập nhật danh sách ngay.
 */
public class SavedJobsFragment extends Fragment implements JobAdapter.Listener {
    private static final String TAB_ALL = "ALL";
    private static final String TAB_OPEN = "OPEN";
    private static final String TAB_SOON = "SOON";

    private FavoriteDbHelper db;
    private JobAdapter adapter;
    private LocationRequester locationRequester;
    private ListView lvSaved;
    private TextView tvSavedCount, tvEmpty;
    private LinearLayout layoutTabs;
    private List<Job> all = new ArrayList<>();
    private double lat = LocationHelper.DEFAULT_LAT;
    private double lng = LocationHelper.DEFAULT_LNG;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new FavoriteDbHelper(requireContext());
        locationRequester = new LocationRequester(this, requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        View root = inflater.inflate(R.layout.fragment_saved, container, false);
        lvSaved = root.findViewById(R.id.lvSaved);
        tvSavedCount = root.findViewById(R.id.tvSavedCount);
        tvEmpty = root.findViewById(R.id.tvEmpty);
        layoutTabs = root.findViewById(R.id.layoutTabs);
        adapter = new JobAdapter(requireContext(), JobAdapter.Mode.SAVED, this);
        lvSaved.setAdapter(adapter);
        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        locationRequester.request(new LocationHelper.Listener() {
            @Override
            public void onLocation(double la, double ln, boolean fromGps) {
                lat = la;
                lng = ln;
                reload();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    /** Đọc lại SQLite, tính khoảng cách và dựng lại dãy tab lọc. */
    private void reload() {
        if (!isAdded()) return;
        all = db.getAllFavorites();
        for (Job j : all) {
            j.setDistanceKm(Math.round(GeoUtils.distanceKm(lat, lng, j.getLat(), j.getLng()) * 10) / 10.0);
        }
        tvSavedCount.setText(all.size() + " tin đã lưu");
        buildTabs();
        showFiltered();
    }

    private void buildTabs() {
        String current = layoutTabs.getChildCount() == 0 ? TAB_ALL : ChipUtils.selectedKey(layoutTabs, TAB_ALL);
        layoutTabs.removeAllViews();
        int open = filterBy(TAB_OPEN).size();
        String[][] tabs = {{"Tất cả (" + all.size() + ")", TAB_ALL}, {"Đang tuyển (" + open + ")", TAB_OPEN},
                {"Sắp hết hạn", TAB_SOON}};
        for (String[] t : tabs) {
            TextView chip = ChipUtils.selectableChip(layoutTabs, t[0], t[1], t[1].equals(current), false, new Runnable() {
                @Override public void run() { showFiltered(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ChipUtils.dp(requireContext(), 8);
            chip.setLayoutParams(lp);
        }
    }

    private void showFiltered() {
        List<Job> list = filterBy(ChipUtils.selectedKey(layoutTabs, TAB_ALL));
        adapter.setJobs(list);
        adapter.setSavedIds(db.getFavoriteIds());
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private List<Job> filterBy(String tab) {
        List<Job> result = new ArrayList<>();
        for (Job j : all) {
            long days = daysLeft(j);
            if (TAB_OPEN.equals(tab) && days < 0) continue;
            if (TAB_SOON.equals(tab) && (days < 0 || days > 3)) continue;
            result.add(j);
        }
        return result;
    }

    /** Số ngày còn lại tới hạn nộp; 9999 nếu không có hạn. */
    private long daysLeft(Job job) {
        String d = job.getDeadline();
        if (d == null || d.length() < 10) return 9999;
        try {
            long ms = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(d.substring(0, 10)).getTime();
            return (ms - System.currentTimeMillis()) / 86400000L;
        } catch (ParseException e) {
            return 9999;
        }
    }

    // ---- JobAdapter.Listener ----
    @Override public void onItemClick(Job job) { Navigator.openDetail(requireContext(), job); }

    @Override
    public void onBookmarkClick(Job job) {
        db.removeFavorite(job.getId());
        Toast.makeText(requireContext(), "Đã bỏ lưu", Toast.LENGTH_SHORT).show();
        reload();
    }

    @Override public void onPrimaryClick(Job job) { Navigator.openApply(requireContext(), job); }

    @Override public void onSecondaryClick(Job job) { Navigator.openDirections(requireContext(), job); }
}
