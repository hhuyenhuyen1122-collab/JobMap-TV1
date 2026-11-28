package com.jobmap.employer;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;
import com.jobmap.core.api.ApiCallback;
import com.jobmap.core.api.ApiClient;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.model.Review;

import java.util.List;
import java.util.Locale;

/**
 * Màn Employer đánh giá ứng viên: 3 tiêu chí (RatingBar 1-5 sao), đề xuất tuyển, nhận xét.
 * Gọi API Retrofit: GET /api/reviews để nạp đánh giá cũ, POST /api/reviews để lưu (tạo mới hoặc cập nhật).
 */
public class EmployerReviewActivity extends AppCompatActivity {

    public static final String EXTRA_APPLICANT_ID = "emp_extra_applicant_id";

    private Applicant applicant;
    private String ownerId;
    private RatingBar rbSkill, rbComm, rbAttitude;
    private CheckBox cbRecommend;
    private EditText etComment;
    private TextView tvAvg, btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.emp_activity_review);

        ownerId = SessionManager.getOwnerId(this);
        applicant = EmployerRepository.get(this).getApplicant(getIntent().getLongExtra(EXTRA_APPLICANT_ID, 0));
        if (applicant == null) {
            EmpUi.toast(this, "Không tìm thấy hồ sơ ứng viên");
            finish();
            return;
        }

        rbSkill = findViewById(R.id.emp_rv_skill);
        rbComm = findViewById(R.id.emp_rv_comm);
        rbAttitude = findViewById(R.id.emp_rv_attitude);
        cbRecommend = findViewById(R.id.emp_rv_recommend);
        etComment = findViewById(R.id.emp_rv_comment);
        tvAvg = findViewById(R.id.emp_rv_avg);
        btnSave = findViewById(R.id.emp_rv_btn_save);

        ((TextView) findViewById(R.id.emp_rv_name)).setText(applicant.name);
        ((TextView) findViewById(R.id.emp_rv_job)).setText("Ứng tuyển: " + applicant.jobTitle);
        EmpUi.applyApplicantBadge((TextView) findViewById(R.id.emp_rv_status), applicant.status);

        RatingBar.OnRatingBarChangeListener listener = (bar, rating, fromUser) -> updateAverage();
        rbSkill.setOnRatingBarChangeListener(listener);
        rbComm.setOnRatingBarChangeListener(listener);
        rbAttitude.setOnRatingBarChangeListener(listener);
        updateAverage();

        findViewById(R.id.emp_rv_back).setOnClickListener(v -> finish());
        findViewById(R.id.emp_rv_btn_cancel).setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> save());

        loadExisting();
    }

    private void updateAverage() {
        float avg = (rbSkill.getRating() + rbComm.getRating() + rbAttitude.getRating()) / 3f;
        tvAvg.setText(avg == 0 ? "Chưa chấm điểm" : String.format(Locale.US, "Điểm trung bình: %.1f / 5 ★", avg));
    }

    private void loadExisting() {
        ApiClient.of(this, EmployerApi.class).getReviews(applicant.id, ownerId).enqueue(new ApiCallback<List<Review>>() {
            @Override
            public void onSuccess(List<Review> list) {
                if (isFinishing() || list == null || list.isEmpty()) return;
                Review r = list.get(0);
                rbSkill.setRating(r.skillRating);
                rbComm.setRating(r.communicationRating);
                rbAttitude.setRating(r.attitudeRating);
                cbRecommend.setChecked(r.recommend);
                etComment.setText(r.comment);
                btnSave.setText("Cập nhật đánh giá");
            }
        });
    }

    private void save() {
        if (rbSkill.getRating() < 1 || rbComm.getRating() < 1 || rbAttitude.getRating() < 1) {
            EmpUi.toast(this, "Hãy chấm đủ 3 tiêu chí (tối thiểu 1 sao)");
            return;
        }
        Review r = new Review();
        r.applicantId = applicant.id;
        r.jobId = applicant.jobId;
        r.ownerId = ownerId;
        r.skillRating = Math.round(rbSkill.getRating());
        r.communicationRating = Math.round(rbComm.getRating());
        r.attitudeRating = Math.round(rbAttitude.getRating());
        r.recommend = cbRecommend.isChecked();
        r.comment = etComment.getText().toString().trim();

        btnSave.setEnabled(false);
        ApiClient.of(this, EmployerApi.class).saveReview(r).enqueue(new ApiCallback<Review>() {
            @Override
            public void onSuccess(Review saved) {
                EmpUi.toast(EmployerReviewActivity.this, "Đã lưu đánh giá");
                finish();
            }

            @Override
            public void onError(String message) {
                btnSave.setEnabled(true);
                EmpUi.toast(EmployerReviewActivity.this, "Không lưu được: " + message);
            }
        });
    }
}
