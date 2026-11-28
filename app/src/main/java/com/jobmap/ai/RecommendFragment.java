
package com.jobmap.ai;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jobmap.R;

import java.util.List;

public class RecommendFragment extends Fragment {

    private RecyclerView rvRecommendedJobs;
    private TextView tvRecommendCount;
    private RecommendAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        // Gắn giao diện màn Việc gợi ý
        return inflater.inflate(
                R.layout.fragment_recommend,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ các thành phần giao diện
        rvRecommendedJobs = view.findViewById(
                R.id.rvRecommendedJobs);

        tvRecommendCount = view.findViewById(
                R.id.tvRecommendCount);

        // Cấu hình danh sách hiển thị theo chiều dọc
        rvRecommendedJobs.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Hiển thị danh sách việc làm gợi ý
        loadRecommendedJobs();
    }

    // Lấy và hiển thị danh sách công việc gợi ý
    private void loadRecommendedJobs() {

        // Hiện tại sử dụng dữ liệu mẫu
        // Sau này tích hợp API lấy việc làm gợi ý
        List<RecommendedJob> jobs =
                RecommendRepository.getRecommendedJobs();

        // Tạo Adapter từ danh sách đã tính điểm
        adapter = new RecommendAdapter(jobs);

        // Gắn Adapter vào RecyclerView
        rvRecommendedJobs.setAdapter(adapter);

        // Hiển thị số lượng công việc được gợi ý
        tvRecommendCount.setText(
                jobs.size() + " công việc được gợi ý"
        );
    }
}
