
package com.jobmap.application;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jobmap.ApplyFragment;
import com.jobmap.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ApplicationFragment extends Fragment {

    private RecyclerView rvApplications;
    private ApplicationAdapter adapter;

    // Danh sách gốc và danh sách sau khi lọc
    private List<Application> applicationList;
    private List<Application> filteredList;

    // Ô tìm kiếm
    private EditText edtSearchApplication;

    // 4 tab trạng thái
    private TextView tabAll;
    private TextView tabProcessing;
    private TextView tabInterview;
    private TextView tabResult;

    // Ghi nhớ tab đang được chọn
    private String currentFilter = "Tất cả";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        // Gắn giao diện XML
        View view = inflater.inflate(
                R.layout.fragment_application, container, false);

        // Ánh xạ RecyclerView và ô tìm kiếm
        rvApplications = view.findViewById(R.id.rvApplications);

        edtSearchApplication =
                view.findViewById(R.id.edtSearchApplication);

        // Ánh xạ 4 tab trạng thái
        tabAll = view.findViewById(R.id.tabApplicationAll);

        tabProcessing =
                view.findViewById(R.id.tabApplicationProcessing);

        tabInterview =
                view.findViewById(R.id.tabApplicationInterview);

        tabResult =
                view.findViewById(R.id.tabApplicationResult);

        // Hiển thị danh sách theo chiều dọc
        rvApplications.setLayoutManager(
                new LinearLayoutManager(requireContext()));

        // Lấy danh sách đơn từ Repository
        // Không tạo thêm dữ liệu mẫu để tránh trùng đơn
        applicationList = ApplicationRepository.getApplications();

        // Ban đầu hiển thị tất cả đơn
        filteredList = new ArrayList<>(applicationList);

        // Tạo Adapter để hiển thị đơn ứng tuyển
        adapter = new ApplicationAdapter(filteredList);

        // Khi rút đơn thành công, cập nhật danh sách
        adapter.setOnApplicationWithdrawnListener(() -> {

            // Đếm lại số đơn theo trạng thái mới
            updateApplicationCounts();

            // Lọc lại theo tab và từ khóa tìm kiếm
            filterApplications();
        });

        // Gắn Adapter vào RecyclerView
        rvApplications.setAdapter(adapter);

        // ==========================================
        // PHẦN 1: XỬ LÝ CÁC TAB TRẠNG THÁI
        // ==========================================

        tabAll.setOnClickListener(
                v -> selectTab("Tất cả", tabAll));

        tabProcessing.setOnClickListener(
                v -> selectTab("Đang xử lý", tabProcessing));

        tabInterview.setOnClickListener(
                v -> selectTab("Phỏng vấn", tabInterview));

        tabResult.setOnClickListener(
                v -> selectTab("Kết quả", tabResult));

        // ==========================================
        // PHẦN 2: XỬ LÝ TÌM KIẾM
        // ==========================================

        edtSearchApplication.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start,
                            int count, int after) {

                        // Không cần xử lý trước khi nhập
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s, int start,
                            int before, int count) {

                        // Tìm kiếm ngay khi nội dung thay đổi
                        filterApplications();
                    }

                    @Override
                    public void afterTextChanged(Editable s) {

                        // Không cần xử lý sau khi nhập
                    }
                });

        // ==========================================
        // PHẦN 3: MỞ MÀN HÌNH ỨNG TUYỂN
        // ==========================================

        view.findViewById(R.id.btnOpenApply)
                .setOnClickListener(v -> {

                    ApplyFragment applyFragment = new ApplyFragment();

                    // Truyền thông tin công việc mẫu
                    Bundle args = new Bundle();

                    args.putString(
                            "jobTitle",
                            "Android Developer Intern");

                    args.putString(
                            "companyName",
                            "Công ty JobMap Demo");

                    applyFragment.setArguments(args);

                    // Chuyển sang màn ứng tuyển
                    getParentFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragmentContainer, applyFragment)
                            .addToBackStack(null)
                            .commit();
                });

        // Giữ tab khi quay về từ form ứng tuyển hoặc khi Android tạo lại Fragment.
        if (savedInstanceState != null) {
            currentFilter = savedInstanceState.getString("applicationFilter", currentFilter);
        }
        switch (currentFilter) {
            case "Đang xử lý":
                updateSelectedTab(tabProcessing);
                break;
            case "Phỏng vấn":
                updateSelectedTab(tabInterview);
                break;
            case "Kết quả":
                updateSelectedTab(tabResult);
                break;
            default:
                updateSelectedTab(tabAll);
        }

        // Cập nhật số lượng đơn trên các tab
        updateApplicationCounts();

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("applicationFilter", currentFilter);
    }

    // ==========================================
    // PHẦN 4: XỬ LÝ CHỌN TAB
    // ==========================================

    private void selectTab(String filter, TextView selectedTab) {

        currentFilter = filter;

        // Cập nhật màu tab đang chọn
        updateSelectedTab(selectedTab);

        // Lọc lại danh sách
        filterApplications();
    }

    // ==========================================
    // PHẦN 5: LỌC TRẠNG THÁI VÀ TÌM KIẾM
    // ==========================================

    private void filterApplications() {

        // Xóa kết quả lọc cũ
        filteredList.clear();

        // Lấy nội dung tìm kiếm
        String keyword = edtSearchApplication.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Duyệt danh sách đơn ứng tuyển
        for (Application application : applicationList) {

            String status = application.getStatus();

            // Kiểm tra đơn có thuộc tab đang chọn không
            boolean matchStatus = false;

            switch (currentFilter) {

                case "Tất cả":
                    matchStatus = true;
                    break;

                case "Đang xử lý":
                    matchStatus = application.canWithdraw();
                    break;

                case "Phỏng vấn":
                    matchStatus = "Phỏng vấn".equals(status);
                    break;

                case "Kết quả":
                    matchStatus = isResultStatus(status);
                    break;
            }

            // Cho phép dữ liệu thiếu tên và vẫn hiện đơn khi ô tìm kiếm rỗng.
            boolean matchKeyword = keyword.isEmpty()
                    || containsKeyword(application.getJobTitle(), keyword)
                    || containsKeyword(application.getCompanyName(), keyword);

            // Chỉ thêm khi thỏa cả hai điều kiện
            if (matchStatus && matchKeyword) {
                filteredList.add(application);
            }
        }

        // Cập nhật RecyclerView
        adapter.notifyDataSetChanged();
    }

    private boolean containsKeyword(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    // Dùng cùng tập trạng thái cho danh sách Kết quả và bộ đếm của tab.
    private boolean isResultStatus(String status) {
        return "Đã nhận".equals(status) || "Từ chối".equals(status) || "Đã rút".equals(status);
    }

    // ==========================================
    // PHẦN 6: ĐỔI MÀU TAB ĐANG CHỌN
    // ==========================================

    private void updateSelectedTab(TextView selectedTab) {

        TextView[] tabs = {
                tabAll,
                tabProcessing,
                tabInterview,
                tabResult
        };

        for (TextView tab : tabs) {

            if (tab == selectedTab) {

                // Tab đang được chọn
                tab.setBackgroundResource(
                        R.drawable.bg_application_tab_selected);

                tab.setTextColor(0xFFFFFFFF);

            } else {

                // Tab không được chọn
                tab.setBackgroundResource(
                        R.drawable.bg_application_tab_normal);

                tab.setTextColor(0xFF172B4D);
            }
        }
    }

    // ==========================================
    // PHẦN 7: ĐẾM SỐ LƯỢNG ĐƠN
    // ==========================================

    private void updateApplicationCounts() {

        int all = applicationList.size();
        int processing = 0;
        int interview = 0;
        int result = 0;

        // Đếm số đơn theo từng trạng thái
        for (Application application : applicationList) {

            String status = application.getStatus();

            if (application.canWithdraw()) {

                processing++;

            } else if ("Phỏng vấn".equals(status)) {

                interview++;

            } else if (isResultStatus(status)) {

                result++;
            }
        }

        // Hiển thị số lượng trên 4 tab
        tabAll.setText("Tất cả (" + all + ")");

        tabProcessing.setText(
                "Đang xử lý (" + processing + ")");

        tabInterview.setText(
                "Phỏng vấn (" + interview + ")");

        tabResult.setText(
                "Kết quả (" + result + ")");
    }

    // ==========================================
    // PHẦN 8: CẬP NHẬT KHI QUAY LẠI MÀN HÌNH
    // ==========================================

    @Override
    public void onResume() {
        super.onResume();

        // Chỉ cập nhật khi giao diện đã được tạo
        if (applicationList != null && adapter != null) {

            // Lấy lại danh sách mới nhất từ Repository
            applicationList.clear();

            applicationList.addAll(
                    ApplicationRepository.getApplications());

            // Cập nhật số lượng đơn
            updateApplicationCounts();

            // Cập nhật danh sách và trạng thái các nút
            // Sau khi ứng tuyển, rút đơn hoặc đánh giá
            filterApplications();
        }
    }
}
