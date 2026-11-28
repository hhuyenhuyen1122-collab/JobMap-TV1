
package com.jobmap.review;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;
import com.jobmap.SystemBarInsets;
import com.jobmap.application.ApplicationRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReviewActivity extends AppCompatActivity {

    private TextView tvReviewJobTitle;
    private TextView tvReviewCompanyName;
    private TextView tvRatingValue;

    private RatingBar rbReviewRating;
    private EditText edtReviewComment;

    private Button btnSubmitReview;
    private Button btnCancelReview;

    private long applicationId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review);
        SystemBarInsets.applyTo(this);

        // Ánh xạ giao diện
        tvReviewJobTitle = findViewById(R.id.tvReviewJobTitle);
        tvReviewCompanyName = findViewById(R.id.tvReviewCompanyName);
        tvRatingValue = findViewById(R.id.tvRatingValue);

        rbReviewRating = findViewById(R.id.rbReviewRating);
        edtReviewComment = findViewById(R.id.edtReviewComment);

        btnSubmitReview = findViewById(R.id.btnSubmitReview);
        btnCancelReview = findViewById(R.id.btnCancelReview);

        // Nhận dữ liệu từ màn hình đơn ứng tuyển
        applicationId = getIntent().getLongExtra("applicationId", -1);

        String jobTitle = getIntent().getStringExtra("jobTitle");
        String companyName = getIntent().getStringExtra("companyName");

        // Kiểm tra ID đơn ứng tuyển
        if (applicationId <= 0) {
            Toast.makeText(this,
                    "Đơn ứng tuyển không hợp lệ",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Kiểm tra trạng thái từ đơn trong phiên, kể cả khi Activity được khôi phục.
        if (!ApplicationRepository.canReviewApplication(applicationId)) {
            Toast.makeText(this, "Đơn chưa đủ điều kiện đánh giá", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Hiển thị thông tin công việc và công ty
        tvReviewJobTitle.setText(jobTitle);
        tvReviewCompanyName.setText(companyName);

        // Cập nhật số sao khi người dùng thay đổi RatingBar
        rbReviewRating.setOnRatingBarChangeListener(
                (ratingBar, rating, fromUser) -> {
                    tvRatingValue.setText((int) rating + "/5");
                }
        );

        // Xử lý nút gửi đánh giá
        btnSubmitReview.setOnClickListener(v -> submitReview());

        // Xử lý nút hủy
        btnCancelReview.setOnClickListener(v -> finish());
    }

    // Phương thức xử lý gửi đánh giá
    private void submitReview() {

        // Lấy số sao và nội dung nhận xét
        int rating = (int) rbReviewRating.getRating();

        String comment = edtReviewComment
                .getText().toString().trim();

        // Kiểm tra người dùng đã chọn sao chưa
        if (rating < 1 || rating > 5) {
            Toast.makeText(this,
                    "Vui lòng chọn từ 1 đến 5 sao",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Kiểm tra nội dung nhận xét
        if (comment.isEmpty()) {
            edtReviewComment.setError("Vui lòng nhập nhận xét");
            return;
        }

        // Kiểm tra lại trạng thái trước khi lưu đánh giá mẫu.
        if (!ApplicationRepository.canReviewApplication(applicationId)) {
            Toast.makeText(this, "Đơn chưa đủ điều kiện đánh giá", Toast.LENGTH_SHORT).show();
            return;
        }

        // Kiểm tra đơn ứng tuyển đã được đánh giá chưa
        if (ReviewRepository.hasReviewed(applicationId)) {
            Toast.makeText(this,
                    "Bạn đã đánh giá đơn ứng tuyển này",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Lấy ngày hiện tại
        String reviewDate = new SimpleDateFormat(
                "dd/MM/yyyy", Locale.getDefault()
        ).format(new Date());

        // Tạo đối tượng đánh giá
        Review review = new Review(
                applicationId,
                rating,
                comment,
                reviewDate
        );

        // Luồng demo chỉ lưu vào bộ nhớ của phiên, chưa gọi dịch vụ SOAP.
        boolean success = ReviewRepository.addReview(review);

        if (success) {
            Toast.makeText(this,
                    "Đã lưu đánh giá mẫu trong phiên",
                    Toast.LENGTH_SHORT).show();

            // Quay về màn hình trước
            finish();

        } else {
            Toast.makeText(this,
                    "Không thể lưu đánh giá mẫu",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
