package com.jobmap.employer;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;
import com.jobmap.core.api.ApiCallback;
import com.jobmap.core.api.ApiClient;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Review;
import java.util.List;
import java.util.Locale;
import android.content.Intent;
import com.jobmap.core.model.Applicant;

/** Hồ sơ ứng viên: thông tin, điểm AI, kinh nghiệm/kỹ năng, xem + tải CV, cập nhật trạng thái tuyển dụng. */
public class ApplicantDetailActivity extends AppCompatActivity {

    public static final String EXTRA_APPLICANT_ID = "emp_extra_applicant_id";

    private long applicantId;
    private Applicant a;
    private Spinner spStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.emp_activity_applicant_detail);
        applicantId = getIntent().getLongExtra(EXTRA_APPLICANT_ID, 0);

        spStatus = findViewById(R.id.emp_ad_status_spinner);
        ArrayAdapter<String> sa = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, Applicant.LABELS);
        sa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spStatus.setAdapter(sa);

        findViewById(R.id.emp_ad_back).setOnClickListener(v -> finish());
        findViewById(R.id.emp_ad_btn_view_cv).setOnClickListener(v -> {
            if (a != null) EmpUi.viewCv(this, a);
        });
        findViewById(R.id.emp_ad_btn_download).setOnClickListener(v -> {
            if (a != null) EmpUi.downloadCv(this, a);
        });
        findViewById(R.id.emp_ad_btn_call).setOnClickListener(v -> {
            if (a != null) EmpUi.dial(this, a.phone);
        });
        findViewById(R.id.emp_ad_btn_mail).setOnClickListener(v -> {
            if (a != null) EmpUi.mail(this, a.email);
        });
        findViewById(R.id.emp_ad_btn_review).setOnClickListener(v -> {
            Intent i = new Intent(this, EmployerReviewActivity.class);
            i.putExtra(EmployerReviewActivity.EXTRA_APPLICANT_ID, applicantId);
            startActivity(i);
        });
        findViewById(R.id.emp_ad_btn_save).setOnClickListener(v -> {
            if (a == null) return;
            String newStatus = Applicant.ALL[spStatus.getSelectedItemPosition()];
            if (newStatus.equals(a.status) && !Applicant.INTERVIEW.equals(newStatus)) {
                EmpUi.toast(this, "Trạng thái chưa thay đổi");
                return;
            }
            EmpUi.changeStatus(this, a, newStatus, this::bind);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        bind();
    }

    private void text(int id, String value) {
        ((TextView) findViewById(id)).setText(value);
    }

    private static String orDash(String s) {
        return s == null || s.trim().isEmpty() ? "—" : s;
    }

    private void bind() {
        a = EmployerRepository.get(this).getApplicant(applicantId);
        if (a == null) {
            finish();
            return;
        }
        text(R.id.emp_ad_code, "Mã đơn: #VN-" + a.id + (a.jobTitle.isEmpty() ? "" : "  •  " + a.jobTitle));
        text(R.id.emp_ad_avatar, EmpUi.initials(a.name));
        text(R.id.emp_ad_name, a.name);
        text(R.id.emp_ad_title, a.title);
        text(R.id.emp_ad_time, "🕒 Ứng tuyển: " + EmpUi.timeAgo(a.appliedAt));
        EmpUi.applyApplicantBadge((TextView) findViewById(R.id.emp_ad_badge), a.status);

        text(R.id.emp_ad_salary, a.expectedSalary + " triệu / tháng");
        text(R.id.emp_ad_address, orDash(a.address));
        text(R.id.emp_ad_phone, orDash(a.phone));
        text(R.id.emp_ad_email, orDash(a.email));

        text(R.id.emp_ad_score, a.aiScore + "%");
        text(R.id.emp_ad_score_label, a.aiScore >= 85 ? "Rất phù hợp" : a.aiScore >= 70 ? "Phù hợp" : "Cần cân nhắc");
        text(R.id.emp_ad_strength, a.aiStrength.isEmpty() ? "" : "✔ Điểm mạnh: " + a.aiStrength);
        text(R.id.emp_ad_concern, a.aiConcern.isEmpty() ? "" : "ⓘ Cần làm rõ: " + a.aiConcern);

        text(R.id.emp_ad_edu, "🎓 Học vấn: " + orDash(a.education));
        text(R.id.emp_ad_exp, "💼 Kinh nghiệm: " + EmpUi.formatYears(a.experienceYears));
        text(R.id.emp_ad_skills, a.skills.isEmpty() ? "" : a.skills.replace(",", "  ·  "));
        text(R.id.emp_ad_summary, a.summary);

        TextView interview = findViewById(R.id.emp_ad_interview);
        if (Applicant.INTERVIEW.equals(a.status) && !a.interviewTime.isEmpty()) {
            interview.setVisibility(View.VISIBLE);
            interview.setText("📅 Lịch phỏng vấn: " + a.interviewTime);
        } else {
            interview.setVisibility(View.GONE);
        }

        boolean hasCv = !a.cvUri.isEmpty();
        text(R.id.emp_ad_cv_name, (a.cvName.isEmpty() ? "CV chưa có tên" : a.cvName)
                + (hasCv ? "" : "  (ứng viên chưa đính kèm file)"));

        spStatus.setSelection(Applicant.indexOf(a.status));
        loadReviewSummary();
    }

    /** Lấy đánh giá đã lưu của nhà tuyển dụng này cho ứng viên (GET /api/reviews). */
    private void loadReviewSummary() {
        final TextView tv = findViewById(R.id.emp_ad_review_summary);
        ApiClient.of(this, EmployerApi.class).getReviews(applicantId, SessionManager.getOwnerId(this))
                .enqueue(new ApiCallback<List<Review>>() {
                    @Override
                    public void onSuccess(List<Review> list) {
                        if (isFinishing()) return;
                        if (list == null || list.isEmpty()) {
                            tv.setText("Chưa có đánh giá");
                            return;
                        }
                        Review r = list.get(0);
                        tv.setText(String.format(Locale.US, "%.1f / 5 ★", r.rating)
                                + (r.recommend ? "  •  Đề xuất tuyển" : "")
                                + (r.comment.isEmpty() ? "" : "\n" + r.comment));
                    }
                });
    }
}
