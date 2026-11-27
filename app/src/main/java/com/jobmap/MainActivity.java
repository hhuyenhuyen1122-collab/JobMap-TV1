package com.jobmap;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import com.jobmap.favorite.SavedJobsFragment;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.ui.HomeFragment;
import com.jobmap.job.ui.HostNavigator;
import com.jobmap.job.ui.JobListFragment;
import com.jobmap.map.MapJobsFragment;

public class MainActivity extends BaseActivity implements HostNavigator {

    private BottomNavigationView bottomNav;

    /**
     * Bật khi tự chọn tab bằng code (showJobList/showMap/showSaved) để listener
     * của BottomNavigationView không chạy lại và ghi đè fragment bằng filter rỗng.
     */
    private boolean suppressNav = false;

    /** BottomNavigationView tự chừa phần thanh điều hướng của máy nên không cần padding đáy. */
    @Override
    protected boolean padBottom() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottomNav);

        bottomNav.setOnItemSelectedListener(item -> {
            // Chọn tab bằng code thì bỏ qua, fragment đã được thay đúng filter rồi
            if (suppressNav) return true;

            int id = item.getItemId();

            if (id == R.id.nav_home) {
                replace(new HomeFragment());

            } else if (id == R.id.nav_jobs) {
                replace(JobListFragment.newInstance(new JobFilter()));

            } else if (id == R.id.nav_map) {
                replace(MapJobsFragment.newInstance(null));

            } else if (id == R.id.nav_saved) {
                replace(new SavedJobsFragment());

            } else {
                replace(new ProfilePlaceholderFragment());
            }

            return true;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    private void replace(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .commit();
    }

    /** Đổi tab đang chọn mà không kích hoạt listener. */
    private void selectTab(int itemId) {
        suppressNav = true;
        bottomNav.setSelectedItemId(itemId);
        suppressNav = false;
    }

    @Override
    public void showJobList(JobFilter filter) {
        selectTab(R.id.nav_jobs);
        replace(JobListFragment.newInstance(filter));
    }

    @Override
    public void showMap(JobFilter filter) {
        selectTab(R.id.nav_map);
        replace(MapJobsFragment.newInstance(filter));
    }

    @Override
    public void showSaved() {
        selectTab(R.id.nav_saved);
        replace(new SavedJobsFragment());
    }

    public static class ProfilePlaceholderFragment extends Fragment {

        @Nullable
        @Override
        public View onCreateView(
                @NonNull LayoutInflater inflater,
                @Nullable ViewGroup container,
                @Nullable Bundle state) {

            TextView tv = new TextView(requireContext());
            tv.setText("Hồ sơ (module của TV1)");
            tv.setGravity(Gravity.CENTER);

            return tv;
        }
    }
}