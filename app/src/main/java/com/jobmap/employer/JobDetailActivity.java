package com.jobmap.employer;

import android.os.Bundle;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.jobmap.R;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.model.Company;
import com.jobmap.core.model.Job;

/** Chi tiết quản lý một tin tuyển dụng: hiệu suất, sửa, đóng/mở, xóa, xem ứng viên. */
public class JobDetailActivity extends AppCompatActivity {

    public static final String EXTRA_JOB_ID = "emp_extra_job_id";

    private long jobId;
    private Job job;
    private SwitchCompat swOpen;
    private boolean binding;   // chặn listener của công tắc khi mình tự gán trạng thái

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.emp_activity_job_detail);
        jobId = getIntent().getLongExtra(EXTRA_JOB_ID, 0);
        swOpen = findViewById(R.id.emp_jd_switch);

        findViewById(R.id.emp_jd_back).setOnClickListener(v -> finish());
        findViewById(R.id.emp_jd_more).setOnClickListener(v -> showMenu(v));
        findViewById(R.id.emp_jd_btn_edit).setOnClickListener(v -> JobActions.edit(this, jobId));
        findViewById(R.id.emp_jd_btn_apps).setOnClickListener(v -> JobActions.openApplicants(this, jobId));
        findViewById(R.id.emp_jd_btn_close).setOnClickListener(v -> {
            if (job != null) JobActions.toggleOpen(this, job, this::bind);
        });
        findViewById(R.id.emp_jd_btn_map).setOnClickListener(v -> {
            if (job != null) EmpUi.openMap(this, job.latitude, job.longitude, job.title, job.address);
        });
        swOpen.setOnCheckedChangeListener((button, checked) -> {
            if (binding || job == null) return;
            // Công tắc chỉ đổi giữa "đang tuyển" và "không nhận hồ sơ"
            if (checked != Job.OPEN.equals(job.status)) JobActions.toggleOpen(this, job, this::bind);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        bind();
    }

    private void showMenu(android.view.View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, 1, 0, "Sửa tin");
        pm.getMenu().add(0, 2, 1, "Xóa tin");
        pm.setOnMenuItemClickListener(item -> {
            if (job == null) return true;
            if (item.getItemId() == 1) JobActions.edit(this, jobId);
            else JobActions.confirmDelete(this, job, this::finish);
            return true;
        });
        pm.show();
    }

    private void bind() {
        EmployerRepository repo = EmployerRepository.get(this);
        job = repo.getJob(jobId);
        if (job == null) {   // tin đã bị xóa
            finish();
            return;
        }
        Company company = repo.getOrCreateCompany(SessionManager.getOwnerId(this));

        ((TextView) findViewById(R.id.emp_jd_code)).setText("#" + job.code);
        EmpUi.applyJobBadge((TextView) findViewById(R.id.emp_jd_status), job);
        ((TextView) findViewById(R.id.emp_jd_title)).setText(job.title);
        ((TextView) findViewById(R.id.emp_jd_company)).setText(
                EmpUi.shortPlace(job.address) + " • " + company.getDisplayName());

        binding = true;
        swOpen.setChecked(Job.OPEN.equals(job.status));
        binding = false;
        ((TextView) findViewById(R.id.emp_jd_switch_hint)).setText(
                Job.OPEN.equals(job.status) ? "Tin đang hiển thị cho ứng viên"
                        : Job.DRAFT.equals(job.status) ? "Tin nháp, chưa hiển thị" : "Tin đã đóng, không nhận hồ sơ");

        ((TextView) findViewById(R.id.emp_jd_posted)).setText(
                "Đăng ngày: " + (Job.DRAFT.equals(job.status) ? "chưa đăng" : EmpUi.formatDate(job.postedAt)));
        TextView left = findViewById(R.id.emp_jd_left);
        if (Job.OPEN.equals(job.status)) {
            int d = job.getDaysLeft();
            left.setText(d < 0 ? "Đã quá hạn" : "Còn: " + d + " ngày nữa");
        } else {
            left.setText("");
        }

        int hired = repo.countApplicantsForJob(jobId, Applicant.HIRED);
        ((TextView) findViewById(R.id.emp_jd_views)).setText(String.valueOf(job.views));
        ((TextView) findViewById(R.id.emp_jd_apps)).setText(String.valueOf(job.applicantCount));
        ((TextView) findViewById(R.id.emp_jd_new)).setText(String.valueOf(job.newCount));
        ((TextView) findViewById(R.id.emp_jd_hired)).setText(hired + " / " + job.quantity);
        ((TextView) findViewById(R.id.emp_jd_btn_apps)).setText(
                "XEM DANH SÁCH " + job.applicantCount + " ỨNG VIÊN" + (job.newCount > 0 ? "  (" + job.newCount + " mới)" : ""));

        ((TextView) findViewById(R.id.emp_jd_salary)).setText(job.getSalaryText());
        ((TextView) findViewById(R.id.emp_jd_type)).setText(job.jobType);
        ((TextView) findViewById(R.id.emp_jd_level)).setText(job.levels.isEmpty() ? "—" : job.levels.replace(",", ", "));

        ((TextView) findViewById(R.id.emp_jd_address)).setText(job.address);
        ((TextView) findViewById(R.id.emp_jd_coords)).setText(
                "Bán kính quét: " + job.radiusKm + " km"
                        + ((job.latitude != 0 || job.longitude != 0) ? "  •  " + job.latitude + ", " + job.longitude : ""));
        ((TextView) findViewById(R.id.emp_jd_desc)).setText(job.description);
        ((TextView) findViewById(R.id.emp_jd_req)).setText(job.requirements);
        ((TextView) findViewById(R.id.emp_jd_benefit)).setText(job.benefits.isEmpty() ? "Chưa cập nhật" : job.benefits);

        TextView btnClose = findViewById(R.id.emp_jd_btn_close);
        btnClose.setText(Job.OPEN.equals(job.status) ? "⏸  ĐÓNG TIN"
                : Job.DRAFT.equals(job.status) ? "▶  ĐĂNG TIN" : "▶  MỞ LẠI TIN");
    }
}
