
package com.jobmap.application;

import android.app.AlertDialog;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jobmap.R;
import com.jobmap.review.ReviewActivity;
import com.jobmap.review.ReviewRepository;

import java.util.List;

public class ApplicationAdapter
        extends RecyclerView.Adapter<ApplicationAdapter.ViewHolder> {

    private final List<Application> applicationList;

    // Interface để báo cho Fragment khi đơn đã được rút
    public interface OnApplicationWithdrawnListener {
        void onApplicationWithdrawn();
    }

    private OnApplicationWithdrawnListener listener;

    // Nhận danh sách đơn ứng tuyển
    public ApplicationAdapter(List<Application> applicationList) {
        this.applicationList = applicationList;
    }

    // Gắn sự kiện để Fragment cập nhật danh sách
    public void setOnApplicationWithdrawnListener(
            OnApplicationWithdrawnListener listener) {
        this.listener = listener;
    }

    // Tạo giao diện cho từng đơn
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_application, parent, false);

        return new ViewHolder(view);
    }

    // Đưa dữ liệu vào giao diện
    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder, int position) {

        Application application = applicationList.get(position);

        holder.tvJobTitle.setText(application.getJobTitle());
        holder.tvCompanyName.setText(application.getCompanyName());
        holder.tvApplicationDate.setText(
                application.getApplicationDate());
        holder.tvApplicationStatus.setText(application.getStatus());

        // ==========================================
        // PHẦN 1: XỬ LÝ RÚT ĐƠN ỨNG TUYỂN
        // ==========================================

        // Chỉ cho rút đơn chưa đến giai đoạn phỏng vấn
        if (application.canWithdraw()) {
            holder.btnWithdrawApplication.setVisibility(View.VISIBLE);
        } else {
            holder.btnWithdrawApplication.setVisibility(View.GONE);
        }

        // Nhấn nút Rút đơn
        holder.btnWithdrawApplication.setOnClickListener(v -> {

            new AlertDialog.Builder(v.getContext())
                    .setTitle("Xác nhận rút đơn")
                    .setMessage(
                            "Bạn có chắc muốn rút đơn ứng tuyển:\n"
                                    + application.getJobTitle()
                                    + "\n\nCông ty: "
                                    + application.getCompanyName()
                                    + "?"
                    )
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Rút đơn", (dialog, which) -> {

                        // Rút đúng đơn đang được chọn
                        boolean success =
                                ApplicationRepository
                                        .withdrawApplication(application);

                        if (success) {

                            Toast.makeText(
                                    v.getContext(),
                                    "Đã rút đơn thành công (dữ liệu mẫu)",
                                    Toast.LENGTH_SHORT
                            ).show();

                            // Thông báo Fragment cập nhật lại các tab
                            if (listener != null) {
                                listener.onApplicationWithdrawn();
                            } else {
                                notifyDataSetChanged();
                            }

                        } else {

                            Toast.makeText(
                                    v.getContext(),
                                    "Không thể rút đơn này",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    })
                    .show();
        });

        // ==========================================
        // PHẦN 2: XỬ LÝ ĐÁNH GIÁ CÔNG TY (MỚI)
        // ==========================================

        // Kiểm tra trạng thái có đủ điều kiện đánh giá
        boolean canReview = application.canReview();

        // Kiểm tra đơn đã được đánh giá chưa
        boolean alreadyReviewed =
                ReviewRepository.hasReviewed(
                        application.getApplicationId());

        // Thiết lập lại nút cho từng đơn ứng tuyển
        holder.btnReviewCompany.setVisibility(
                canReview ? View.VISIBLE : View.GONE);

        holder.btnReviewCompany.setEnabled(!alreadyReviewed);

        // Thay đổi nội dung nút nếu đã đánh giá
        if (alreadyReviewed) {
            holder.btnReviewCompany.setText("Đã đánh giá");
        } else {
            holder.btnReviewCompany.setText("Đánh giá công ty");
        }

        // Xử lý khi nhấn nút Đánh giá công ty
        holder.btnReviewCompany.setOnClickListener(v -> {

            // Kiểm tra lại trạng thái hiện tại
            if (!application.canReview()) {

                Toast.makeText(
                        v.getContext(),
                        "Đơn chưa đủ điều kiện đánh giá",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            // Không cho đánh giá trùng
            if (ReviewRepository.hasReviewed(
                    application.getApplicationId())) {

                Toast.makeText(
                        v.getContext(),
                        "Bạn đã đánh giá đơn này",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            // Tạo Intent để mở màn hình đánh giá
            Intent intent = new Intent(
                    v.getContext(),
                    ReviewActivity.class
            );

            // Truyền thông tin đơn ứng tuyển
            intent.putExtra(
                    "applicationId",
                    application.getApplicationId());

            intent.putExtra(
                    "jobTitle",
                    application.getJobTitle());

            intent.putExtra(
                    "companyName",
                    application.getCompanyName());

            // Mở ReviewActivity
            v.getContext().startActivity(intent);
        });
    }

    // Số lượng đơn ứng tuyển
    @Override
    public int getItemCount() {
        return applicationList.size();
    }

    // Ánh xạ các thành phần giao diện
    public static class ViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvJobTitle;
        TextView tvCompanyName;
        TextView tvApplicationDate;
        TextView tvApplicationStatus;

        Button btnWithdrawApplication;

        // Nút đánh giá công ty
        Button btnReviewCompany;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvJobTitle =
                    itemView.findViewById(R.id.tvJobTitle);

            tvCompanyName =
                    itemView.findViewById(R.id.tvCompanyName);

            tvApplicationDate =
                    itemView.findViewById(R.id.tvApplicationDate);

            tvApplicationStatus =
                    itemView.findViewById(R.id.tvApplicationStatus);

            // Ánh xạ nút Rút đơn
            btnWithdrawApplication =
                    itemView.findViewById(R.id.btnWithdrawApplication);

            // Ánh xạ nút Đánh giá công ty
            btnReviewCompany =
                    itemView.findViewById(R.id.btnReviewCompany);
        }
    }
}
