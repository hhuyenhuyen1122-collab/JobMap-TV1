
package com.jobmap.ai;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jobmap.R;

import java.util.List;

public class RecommendAdapter
        extends RecyclerView.Adapter<RecommendAdapter.ViewHolder> {

    // Danh sách công việc được gợi ý
    private final List<RecommendedJob> jobList;

    // Hàm khởi tạo Adapter
    public RecommendAdapter(List<RecommendedJob> jobList) {
        this.jobList = jobList;
    }

    // Tạo giao diện cho từng công việc
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recommended_job,
                        parent, false);

        return new ViewHolder(view);
    }

    // Đưa dữ liệu công việc vào giao diện
    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder, int position) {

        // Lấy công việc tại vị trí hiện tại
        RecommendedJob job = jobList.get(position);

        // Hiển thị tên công việc
        holder.tvJobTitle.setText(job.getJobTitle());

        // Hiển thị tên công ty
        holder.tvCompanyName.setText(job.getCompanyName());

        // Hiển thị rõ khi dữ liệu khoảng cách không hợp lệ.
        double distance = job.getDistance();
        holder.tvDistance.setText(
                MatchingEngine.isValidDistance(distance)
                        ? "Khoảng cách: " + distance + " km"
                        : "Khoảng cách: Chưa xác định"
        );

        // Lấy điểm phù hợp đã tính
        int score = job.getMatchScore();

        // Hiển thị phần trăm phù hợp
        holder.tvMatchScore.setText(score + "%");

        // Cập nhật thanh tiến trình theo điểm
        holder.pbMatchScore.setProgress(score);
    }

    // Trả về số lượng công việc
    @Override
    public int getItemCount() {
        return jobList.size();
    }

    // Ánh xạ các thành phần giao diện
    public static class ViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvJobTitle;
        TextView tvCompanyName;
        TextView tvDistance;
        TextView tvMatchScore;
        ProgressBar pbMatchScore;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvJobTitle = itemView.findViewById(
                    R.id.tvRecommendJobTitle);

            tvCompanyName = itemView.findViewById(
                    R.id.tvRecommendCompanyName);

            tvDistance = itemView.findViewById(
                    R.id.tvRecommendDistance);

            tvMatchScore = itemView.findViewById(
                    R.id.tvMatchScore);

            pbMatchScore = itemView.findViewById(
                    R.id.pbMatchScore);
        }
    }
}
