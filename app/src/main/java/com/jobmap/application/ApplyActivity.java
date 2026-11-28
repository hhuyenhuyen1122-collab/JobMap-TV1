
package com.jobmap.application;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ApplyActivity extends AppCompatActivity {

    private TextView tvApplyJobTitle;
    private TextView tvApplyCompanyName;
    private RadioGroup rgApplyCV;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sử dụng giao diện ứng tuyển đã tạo
        setContentView(R.layout.fragment_apply);

        tvApplyJobTitle = findViewById(R.id.tvApplyJobTitle);
        tvApplyCompanyName = findViewById(R.id.tvApplyCompanyName);
        rgApplyCV = findViewById(R.id.rgApplyCV);

        Button btnSubmit = findViewById(R.id.btnSubmitApplication);
        Button btnCancel = findViewById(R.id.btnCancelApplication);

        // Nhận thông tin công việc từ màn hình trước
        String jobTitle = getIntent().getStringExtra("jobTitle");
        String companyName = getIntent().getStringExtra("companyName");

        if (jobTitle != null) {
            tvApplyJobTitle.setText(jobTitle);
        }

        if (companyName != null) {
            tvApplyCompanyName.setText(companyName);
        }

        // Nhấn nút ứng tuyển
        btnSubmit.setOnClickListener(v -> {

            int selectedId = rgApplyCV.getCheckedRadioButtonId();

            if (selectedId == -1) {
                Toast.makeText(this,
                        "Vui lòng chọn CV",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            RadioButton selectedCV = findViewById(selectedId);
            String cvName = selectedCV.getText().toString();

            // Xác nhận trước khi gửi đơn
            new AlertDialog.Builder(this)
                    .setTitle("Xác nhận ứng tuyển")
                    .setMessage(
                            "Công việc: " + tvApplyJobTitle.getText()
                                    + "\nCông ty: " + tvApplyCompanyName.getText()
                                    + "\nCV: " + cvName
                                    + "\n\nBạn muốn gửi đơn ứng tuyển?"
                    )
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xác nhận", (dialog, which) -> {

                        String date = new SimpleDateFormat(
                                "dd/MM/yyyy",
                                Locale.getDefault()
                        ).format(new Date());

                        // Giữ CV đã chọn nếu màn ứng tuyển được mở dưới dạng Activity.
                        Application application = new Application(
                                tvApplyJobTitle.getText().toString(),
                                tvApplyCompanyName.getText().toString(),
                                "Ngày ứng tuyển: " + date,
                                "Đã ứng tuyển",
                                cvName
                        );

                        // Lưu vào Repository
                        ApplicationRepository.addApplication(application);

                        Toast.makeText(this,
                                "Ứng tuyển thành công (dữ liệu mẫu)",
                                Toast.LENGTH_SHORT).show();

                        // Quay về lịch sử ứng tuyển
                        finish();
                    })
                    .show();
        });

        // Nút Hủy
        btnCancel.setOnClickListener(v -> finish());
    }
}
