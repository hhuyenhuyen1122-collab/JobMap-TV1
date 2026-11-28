package com.jobmap;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.jobmap.core.session.SessionManager;

/**
 * Khung điều hướng chung của app (FrameLayout + FragmentTransaction, thanh tab dưới tự dựng bằng LinearLayout).
 *
 * Tab hiển thị theo vai trò đăng nhập (SessionManager.getRole):
 *  - Nhà tuyển dụng: Trang chủ, Tin tuyển, Ứng viên, Công ty
 *  - Người tìm việc: Việc làm, Gần bạn, Yêu thích, Thông báo, Hồ sơ
 * Mỗi tab được tạo bằng TÊN LỚP Fragment (bên dưới), nên code vẫn biên dịch được khi bạn khác chưa nộp phần của họ:
 * lớp chưa có thì hiện màn "Chưa có module". Bạn nào đặt tên Fragment khác chỉ cần sửa tên trong mảng tab.
 */
public class MainActivity extends AppCompatActivity {

    // Chỉ số tab của nhà tuyển dụng (HomeFragment dùng để chuyển tab)
    public static final int TAB_EMP_HOME = 0;
    public static final int TAB_EMP_JOBS = 1;
    public static final int TAB_EMP_APPLICANTS = 2;
    public static final int TAB_EMP_COMPANY = 3;

    /** Extra tùy chọn: mở sẵn tab thứ N. */
    public static final String EXTRA_TAB = "main_extra_tab";
    private static final String STATE_TAB = "main_state_tab";

    // {biểu tượng, tên tab, tên lớp Fragment}
    private static final String[][] EMPLOYER_TABS = {
            {"🏠", "Trang chủ", "com.jobmap.employer.HomeFragment"},
            {"💼", "Tin tuyển", "com.jobmap.employer.MyJobsFragment"},
            {"👥", "Ứng viên", "com.jobmap.employer.ApplicantListFragment"},
            {"🏢", "Công ty", "com.jobmap.employer.CompanyProfileFragment"}};

    private static final String[][] CANDIDATE_TABS = {
            {"💼", "Việc làm", "com.jobmap.job.JobListFragment"},
            {"📍", "Gần bạn", "com.jobmap.map.NearbyFragment"},
            {"❤", "Yêu thích", "com.jobmap.favorite.FavoriteFragment"},
            {"🔔", "Thông báo", "com.jobmap.notification.NotificationFragment"},
            {"👤", "Hồ sơ", "com.jobmap.profile.ProfileFragment"}};

    private String[][] tabs;
    private TextView[] tabViews;
    private int current = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tabs = SessionManager.isEmployer(this) ? EMPLOYER_TABS : CANDIDATE_TABS;
        buildTabBar();

        if (savedInstanceState == null) {
            showTab(getIntent().getIntExtra(EXTRA_TAB, 0));
        } else {
            current = savedInstanceState.getInt(STATE_TAB, 0);
            highlight(current);   // Fragment đã được FragmentManager tự khôi phục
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

    /** Chuyển tab (các Fragment con cũng gọi hàm này). */
    public void showTab(int index) {
        if (index < 0 || index >= tabs.length) index = 0;
        if (index == current) return;
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main_container, createFragment(tabs[index][2], tabs[index][1]))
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

    /** Màn tạm cho tab mà module tương ứng chưa được ghép vào. */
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
