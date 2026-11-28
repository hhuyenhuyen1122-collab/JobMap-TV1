package com.jobmap;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.jobmap.core.api.ApiClient;
import com.jobmap.core.session.SessionManager;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.ui.HostNavigator;
import com.jobmap.job.ui.JobListFragment;
import com.jobmap.map.MapJobsFragment;

public class MainActivity extends BaseActivity implements HostNavigator {

    // Tab nhà tuyển dụng (employer/HomeFragment dùng các hằng số này)
    public static final int TAB_EMP_HOME = 0;
    public static final int TAB_EMP_JOBS = 1;
    public static final int TAB_EMP_APPLICANTS = 2;
    public static final int TAB_EMP_COMPANY = 3;

    // Tab người tìm việc
    private static final int TAB_JOBS = 1;
    private static final int TAB_MAP = 2;
    private static final int TAB_SAVED = 3;

    public static final String EXTRA_TAB = "main_extra_tab";
    private static final String STATE_TAB = "main_state_tab";

    private static final String[][] EMPLOYER_TABS = {
            {"🏠", "Trang chủ", "com.jobmap.employer.HomeFragment"},
            {"💼", "Tin tuyển", "com.jobmap.employer.MyJobsFragment"},
            {"👥", "Ứng viên", "com.jobmap.employer.ApplicantListFragment"},
            {"🏢", "Công ty", "com.jobmap.employer.CompanyProfileFragment"}};

    private static final String[][] CANDIDATE_TABS = {
        {"🏠", "Trang chủ", "com.jobmap.job.ui.HomeFragment"},
        {"💼", "Tìm việc", "com.jobmap.job.ui.JobListFragment"},
        {"📍", "Bản đồ", "com.jobmap.map.MapJobsFragment"},
        {"❤", "Đã lưu", "com.jobmap.favorite.SavedJobsFragment"},
        {"👤", "Hồ sơ", "com.jobmap.profile.ProfileFragment"},

        // Module 4
        {"📄", "Đơn ứng tuyển", "com.jobmap.application.ApplicationFragment"},
        {"✨", "Việc gợi ý", "com.jobmap.ai.RecommendFragment"},
        {"🔔", "Thông báo", "com.jobmap.notification.NotificationFragment"}
};

    private String[][] tabs;
    private TextView[] tabViews;
    private int current = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ApiClient.init(this);
        setContentView(R.layout.activity_main);

        // TẠM THỜI: chưa có màn đăng nhập của TV1 thì cho chọn vai trò.
        // Khi TV1 xong: xóa khối if này, đổi launcher sang LoginActivity.
        if (!SessionManager.isLoggedIn(this)) {
            new AlertDialog.Builder(this)
                    .setTitle("Bạn là ai? (chọn tạm, chờ màn đăng nhập)")
                    .setCancelable(false)
                    .setItems(new String[]{"Người tìm việc", "Nhà tuyển dụng"}, (d, which) -> {
                        String role = which == 0 ? SessionManager.ROLE_CANDIDATE : SessionManager.ROLE_EMPLOYER;
                        String uid = which == 0 ? "demo_candidate" : "demo_employer";
                        SessionManager.saveLogin(this, uid, role, "Demo", "");
                        recreate();
                    })
                    .show();
            return;
        }

        tabs = SessionManager.isEmployer(this) ? EMPLOYER_TABS : CANDIDATE_TABS;
        buildTabBar();

        if (savedInstanceState == null) {
            showTab(getIntent().getIntExtra(EXTRA_TAB, 0));
        } else {
            current = savedInstanceState.getInt(STATE_TAB, 0);
            highlight(current);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, current);
    }

    private void buildTabBar() {
        LinearLayout bar = findViewById(R.id.main_bottom_bar);
        bar.removeAllViews();
        tabViews = new TextView[tabs.length];
        for (int i = 0; i < tabs.length; i++) {
            TextView t = new TextView(this);
            t.setText(tabs[i][0] + "\n" + tabs[i][1]);
            t.setTextSize(11);
            t.setGravity(Gravity.CENTER);
            t.setClickable(true);
            t.setFocusable(true);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            final int index = i;
            t.setOnClickListener(v -> showTab(index));
            bar.addView(t);
            tabViews[i] = t;
        }
    }

    /** Chuyển tab (Fragment con cũng gọi hàm này). */
    public void showTab(int index) {
        if (index < 0 || index >= tabs.length) index = 0;
        if (index == current) return;
        open(index, createFragment(tabs[index][2], tabs[index][1]));
    }

    /** Thay fragment và sáng tab tương ứng; không chặn khi trùng tab để áp được filter mới. */
    private void open(int index, Fragment f) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main_container, f)
                .commit();
        current = index;
        highlight(index);
    }

    private void highlight(int index) {
        for (int i = 0; i < tabViews.length; i++) {
            boolean sel = i == index;
            tabViews[i].setTextColor(sel ? Color.parseColor("#2563EB") : Color.parseColor("#64748B"));
            tabViews[i].setBackgroundColor(sel ? Color.parseColor("#EBF3FE") : Color.TRANSPARENT);
        }
    }

    private Fragment createFragment(String className, String title) {
        try {
            return (Fragment) Class.forName(className).getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            return PlaceholderFragment.newInstance(title + " (" + className + ")");
        }
    }

    // ---- HostNavigator: Fragment của Module 2 gọi để chuyển tab ----
    @Override
    public void showJobList(JobFilter filter) {
        open(TAB_JOBS, JobListFragment.newInstance(filter));
    }

    @Override
    public void showMap(JobFilter filter) {
        open(TAB_MAP, MapJobsFragment.newInstance(filter));
    }

    @Override
    public void showSaved() {
        showTab(TAB_SAVED);
    }

    /** Màn tạm cho tab mà module tương ứng chưa được ghép vào (vd: Hồ sơ của TV1). */
    public static class PlaceholderFragment extends Fragment {
        private static final String ARG = "label";

        static PlaceholderFragment newInstance(String label) {
            PlaceholderFragment f = new PlaceholderFragment();
            Bundle b = new Bundle();
            b.putString(ARG, label);
            f.setArguments(b);
            return f;
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
            TextView tv = new TextView(requireContext());
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(48, 48, 48, 48);
            tv.setTextColor(Color.parseColor("#475569"));
            tv.setText("Chưa có module:\n" + (getArguments() == null ? "" : getArguments().getString(ARG)));
            return tv;
        }
    }
}