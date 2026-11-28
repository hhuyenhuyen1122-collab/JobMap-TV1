package com.jobmap.employer;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.jobmap.R;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Job;

import java.util.Calendar;

/**
 * Tạo tin mới (không truyền EXTRA_JOB_ID) hoặc sửa tin (truyền EXTRA_JOB_ID).
 * Nút "Lưu nháp" lưu trạng thái DRAFT, nút chính đăng / cập nhật tin.
 */
public class JobFormActivity extends AppCompatActivity {

    public static final String EXTRA_JOB_ID = "emp_extra_job_id";
    private static final String[] LEVELS = {"Thực tập sinh", "Fresher", "Junior", "Middle", "Senior", "Trưởng nhóm"};

    private Job editing;
    private long deadlineMs;
    private int quantity = 1;

    private EditText etTitle, etMin, etMax, etAddress, etLat, etLng, etRadius, etDesc, etReq, etBenefit;
    private Spinner spCategory;
    private CheckBox[] cbLevels;
    private RadioGroup rgType, rgMode;
    private SwitchCompat swShowSalary, swAutoClose;
    private TextView tvQty, tvDeadline, btnSubmit, btnDraft;
    private View salaryBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.emp_activity_job_form);

        etTitle = findViewById(R.id.emp_jf_title);
        etMin = findViewById(R.id.emp_jf_min);
        etMax = findViewById(R.id.emp_jf_max);
        etAddress = findViewById(R.id.emp_jf_address);
        etLat = findViewById(R.id.emp_jf_lat);
        etLng = findViewById(R.id.emp_jf_lng);
        etRadius = findViewById(R.id.emp_jf_radius);
        etDesc = findViewById(R.id.emp_jf_desc);
        etReq = findViewById(R.id.emp_jf_req);
        etBenefit = findViewById(R.id.emp_jf_benefit);
        spCategory = findViewById(R.id.emp_jf_category);
        rgType = findViewById(R.id.emp_jf_type);
        rgMode = findViewById(R.id.emp_jf_salary_mode);
        swShowSalary = findViewById(R.id.emp_jf_show_salary);
        swAutoClose = findViewById(R.id.emp_jf_auto_close);
        tvQty = findViewById(R.id.emp_jf_qty);
        tvDeadline = findViewById(R.id.emp_jf_deadline);
        btnSubmit = findViewById(R.id.emp_jf_btn_submit);
        btnDraft = findViewById(R.id.emp_jf_btn_draft);
        salaryBox = findViewById(R.id.emp_jf_salary_box);
        cbLevels = new CheckBox[]{
                findViewById(R.id.emp_jf_lv0), findViewById(R.id.emp_jf_lv1), findViewById(R.id.emp_jf_lv2),
                findViewById(R.id.emp_jf_lv3), findViewById(R.id.emp_jf_lv4), findViewById(R.id.emp_jf_lv5)};

        ArrayAdapter<String> catAdapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, EmpUi.CATEGORIES);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(catAdapter);

        // Ẩn ô nhập lương khi chọn "Thỏa thuận"
        rgMode.setOnCheckedChangeListener((group, checkedId) ->
                salaryBox.setVisibility(checkedId == R.id.emp_jf_mode_negotiable ? View.GONE : View.VISIBLE));

        findViewById(R.id.emp_jf_minus).setOnClickListener(v -> setQuantity(quantity - 1));
        findViewById(R.id.emp_jf_plus).setOnClickListener(v -> setQuantity(quantity + 1));
        tvDeadline.setOnClickListener(v -> pickDeadline());
        findViewById(R.id.emp_jf_back).setOnClickListener(v -> finish());
        findViewById(R.id.emp_jf_btn_cancel).setOnClickListener(v -> finish());
        btnDraft.setOnClickListener(v -> save(true));
        btnSubmit.setOnClickListener(v -> save(false));
        findViewById(R.id.emp_jf_btn_map).setOnClickListener(v -> EmpUi.openMap(this,
                EmpUi.parseDouble(etLat.getText().toString(), 0), EmpUi.parseDouble(etLng.getText().toString(), 0),
                etTitle.getText().toString(), etAddress.getText().toString()));

        long jobId = getIntent().getLongExtra(EXTRA_JOB_ID, 0);
        if (jobId > 0) editing = EmployerRepository.get(this).getJob(jobId);

        if (editing != null) {
            ((TextView) findViewById(R.id.emp_jf_header)).setText("Chỉnh sửa tin tuyển dụng");
            fill(editing);
            boolean isDraft = Job.DRAFT.equals(editing.status);
            btnSubmit.setText(isDraft ? "Đăng tin" : "Cập nhật tin");
            btnDraft.setVisibility(isDraft ? View.VISIBLE : View.GONE);   // tin đang chạy không quay về nháp
        } else {
            deadlineMs = System.currentTimeMillis() + 30L * 86400000L;
            showDeadline();
            etRadius.setText("5");
            // Gợi ý địa chỉ từ hồ sơ công ty
            com.jobmap.core.model.Company c = EmployerRepository.get(this)
                    .getOrCreateCompany(SessionManager.getOwnerId(this));
            etAddress.setText(c.address);
            if (c.latitude != 0) etLat.setText(String.valueOf(c.latitude));
            if (c.longitude != 0) etLng.setText(String.valueOf(c.longitude));
        }
    }

    private void fill(Job j) {
        etTitle.setText(j.title);
        for (int i = 0; i < EmpUi.CATEGORIES.length; i++) {
            if (EmpUi.CATEGORIES[i].equals(j.category)) spCategory.setSelection(i);
        }
        String levels = "," + j.levels + ",";
        for (int i = 0; i < LEVELS.length; i++) cbLevels[i].setChecked(levels.contains("," + LEVELS[i] + ","));
        for (int i = 0; i < rgType.getChildCount(); i++) {
            RadioButton rb = (RadioButton) rgType.getChildAt(i);
            if (rb.getText().toString().equals(j.jobType)) rb.setChecked(true);
        }
        if (j.negotiable) {
            ((RadioButton) findViewById(R.id.emp_jf_mode_negotiable)).setChecked(true);
        } else {
            etMin.setText(String.valueOf(j.salaryMin));
            etMax.setText(String.valueOf(j.salaryMax));
        }
        swShowSalary.setChecked(j.showSalary);
        etAddress.setText(j.address);
        etLat.setText(j.latitude != 0 ? String.valueOf(j.latitude) : "");
        etLng.setText(j.longitude != 0 ? String.valueOf(j.longitude) : "");
        etRadius.setText(String.valueOf(j.radiusKm));
        etDesc.setText(j.description);
        etReq.setText(j.requirements);
        etBenefit.setText(j.benefits);
        setQuantity(j.quantity);
        deadlineMs = j.deadline;
        showDeadline();
        swAutoClose.setChecked(j.autoClose);
    }

    private void setQuantity(int q) {
        quantity = Math.max(1, Math.min(999, q));
        tvQty.setText(String.valueOf(quantity));
    }

    private void showDeadline() {
        tvDeadline.setText(deadlineMs > 0 ? EmpUi.formatDate(deadlineMs) : "Chọn ngày");
    }

    private void pickDeadline() {
        Calendar cal = Calendar.getInstance();
        if (deadlineMs > 0) cal.setTimeInMillis(deadlineMs);
        DatePickerDialog dlg = new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar c = Calendar.getInstance();
            c.set(y, m, d, 23, 59, 59);
            deadlineMs = c.getTimeInMillis();
            showDeadline();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dlg.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dlg.show();
    }

    private String selectedLevels() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cbLevels.length; i++) {
            if (cbLevels[i].isChecked()) {
                if (sb.length() > 0) sb.append(",");
                sb.append(LEVELS[i]);
            }
        }
        return sb.toString();
    }

    private boolean require(EditText et, String message) {
        if (et.getText().toString().trim().isEmpty()) {
            et.setError(message);
            et.requestFocus();
            return false;
        }
        return true;
    }

    private void save(boolean asDraft) {
        if (!require(etTitle, "Vui lòng nhập tiêu đề công việc")) return;

        boolean negotiable = rgMode.getCheckedRadioButtonId() == R.id.emp_jf_mode_negotiable;
        int min = EmpUi.parseInt(etMin.getText().toString(), 0);
        int max = EmpUi.parseInt(etMax.getText().toString(), 0);

        if (!asDraft) {
            if (selectedLevels().isEmpty()) {
                EmpUi.toast(this, "Hãy chọn ít nhất một cấp bậc");
                return;
            }
            if (!negotiable && (min <= 0 || max < min)) {
                etMax.setError("Khoảng lương không hợp lệ (đến ≥ từ > 0)");
                etMax.requestFocus();
                return;
            }
            if (!require(etAddress, "Vui lòng nhập địa chỉ làm việc")) return;
            if (!require(etDesc, "Vui lòng nhập mô tả công việc")) return;
            if (!require(etReq, "Vui lòng nhập yêu cầu ứng viên")) return;
            if (deadlineMs < System.currentTimeMillis()) {
                EmpUi.toast(this, "Hạn nộp hồ sơ phải sau hôm nay");
                return;
            }
        }

        Job j = editing != null ? editing : new Job();
        j.ownerId = SessionManager.getOwnerId(this);
        j.title = etTitle.getText().toString().trim();
        j.category = EmpUi.CATEGORIES[spCategory.getSelectedItemPosition()];
        j.levels = selectedLevels();
        RadioButton type = findViewById(rgType.getCheckedRadioButtonId());
        j.jobType = type != null ? type.getText().toString() : "Toàn thời gian";
        j.negotiable = negotiable;
        j.salaryMin = negotiable ? 0 : min;
        j.salaryMax = negotiable ? 0 : max;
        j.showSalary = swShowSalary.isChecked();
        j.address = etAddress.getText().toString().trim();
        j.latitude = EmpUi.parseDouble(etLat.getText().toString(), 0);
        j.longitude = EmpUi.parseDouble(etLng.getText().toString(), 0);
        j.radiusKm = Math.max(1, EmpUi.parseInt(etRadius.getText().toString(), 5));
        j.description = etDesc.getText().toString().trim();
        j.requirements = etReq.getText().toString().trim();
        j.benefits = etBenefit.getText().toString().trim();
        j.quantity = quantity;
        j.deadline = deadlineMs;
        j.autoClose = swAutoClose.isChecked();

        if (asDraft) j.status = Job.DRAFT;
        else if (editing == null || Job.DRAFT.equals(editing.status)) {
            j.status = Job.OPEN;
            j.postedAt = System.currentTimeMillis();
        }
        // sửa tin đang mở / đã đóng thì giữ nguyên trạng thái

        EmployerRepository repo = EmployerRepository.get(this);
        if (editing != null) {
            repo.updateJob(j);
            EmpUi.toast(this, asDraft ? "Đã lưu nháp" : "Đã cập nhật tin");
        } else {
            long id = repo.insertJob(j);
            if (id < 0) {
                EmpUi.toast(this, "Lưu tin thất bại");
                return;
            }
            EmpUi.toast(this, asDraft ? "Đã lưu nháp" : "Đã đăng tin");
        }
        finish();
    }
}
