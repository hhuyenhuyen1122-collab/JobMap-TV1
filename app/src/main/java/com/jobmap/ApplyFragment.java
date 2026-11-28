
package com.jobmap;


import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jobmap.application.Application;
import com.jobmap.application.ApplicationFragment;
import com.jobmap.application.ApplicationRepository;

public class ApplyFragment extends Fragment {

    private TextView tvApplyJobTitle;
    private TextView tvApplyCompanyName;
    private RadioGroup rgApplyCV;
    private Button btnSubmitApplication;
    private Button btnCancelApplication;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        // Gắn giao diện ứng tuyển
        View view = inflater.inflate(
                R.layout.fragment_apply, container, false);

        // Ánh xạ các thành phần trong XML
        tvApplyJobTitle = view.findViewById(R.id.tvApplyJobTitle);
        tvApplyCompanyName = view.findViewById(R.id.tvApplyCompanyName);
        rgApplyCV = view.findViewById(R.id.rgApplyCV);
        btnSubmitApplication =
                view.findViewById(R.id.btnSubmitApplication);
        btnCancelApplication =
                view.findViewById(R.id.btnCancelApplication);

        // Nhận thông tin công việc nếu màn hình trước truyền sang
        Bundle args = getArguments();

        if (args != null) {
            tvApplyJobTitle.setText(
                    args.getString("jobTitle", "Nhân viên IT Support"));

            tvApplyCompanyName.setText(
                    args.getString("companyName", "Công ty ABC"));
        }

        // Nhấn nút Ứng tuyển ngay
        btnSubmitApplication.setOnClickListener(v -> {

            // Lấy CV đang được chọn
            int selectedId = rgApplyCV.getCheckedRadioButtonId();

            if (selectedId == -1) {
                Toast.makeText(
                        requireContext(),
                        "Vui lòng chọn CV",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            RadioButton selectedCV = view.findViewById(selectedId);
            String cvName = selectedCV.getText().toString();


            // Hiện hộp thoại xác nhận ứng tuyển
            new AlertDialog.Builder(requireContext())
                    .setTitle("Xác nhận ứng tuyển")
                    .setMessage(
                            "Công việc: " + tvApplyJobTitle.getText()
                                    + "\nCông ty: " + tvApplyCompanyName.getText()
                                    + "\nCV: " + cvName
                                    + "\n\nBạn muốn gửi đơn ứng tuyển?"
                    )
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xác nhận", (dialog, which) -> {

                        // Lấy ngày ứng tuyển hiện tại
                        String date = new SimpleDateFormat(
                                "dd/MM/yyyy", Locale.getDefault()
                        ).format(new Date());

                        // Tạo đơn ứng tuyển mẫu và giữ CV đã chọn trong dữ liệu phiên.
                        Application newApplication = new Application(
                                tvApplyJobTitle.getText().toString(),
                                tvApplyCompanyName.getText().toString(),
                                "Ngày ứng tuyển: " + date,
                                "Đã ứng tuyển",
                                cvName
                        );

                        // Lưu đơn vào danh sách dùng chung
                        ApplicationRepository.addApplication(newApplication);

                        Toast.makeText(
                                requireContext(),
                                "Ứng tuyển thành công (dữ liệu mẫu)",
                                Toast.LENGTH_SHORT
                        ).show();

                        // Quay lại màn hình trước
                        if (getParentFragmentManager()
                                .getBackStackEntryCount() > 0) {

                            getParentFragmentManager().popBackStack();

                        } else {

                            // Mở lịch sử nếu không có màn hình trước
                            getParentFragmentManager()
                                    .beginTransaction()
                                    .replace(
                                            R.id.fragmentContainer,
                                            new ApplicationFragment()
                                    )
                                    .commit();
                        }
                    })
                    .show();

        });

        // Nhấn nút Hủy
        btnCancelApplication.setOnClickListener(v -> {

            // Quay về màn hình trước nếu có
            if (getParentFragmentManager()
                    .getBackStackEntryCount() > 0) {

                getParentFragmentManager().popBackStack();

            } else {
                Toast.makeText(
                        requireContext(),
                        "Không có màn hình trước để quay lại",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });


        return view;
    }
}
