package com.jobmap.employer;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jobmap.R;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Company;

/** Tab "Công ty": xem hồ sơ nhà tuyển dụng / thông tin công ty. */
public class CompanyProfileFragment extends Fragment {

    private ImageView ivCover, ivLogo;
    private TextView tvName, tvShort, tvVerified, tvSize, tvIndustry, tvYear, tvTax, tvWeb, tvAddress, tvDesc, tvBenefits;
    private Company company;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        return inflater.inflate(R.layout.emp_fragment_company, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        ivCover = v.findViewById(R.id.emp_cp_cover);
        ivLogo = v.findViewById(R.id.emp_cp_logo);
        tvName = v.findViewById(R.id.emp_cp_name);
        tvShort = v.findViewById(R.id.emp_cp_short);
        tvVerified = v.findViewById(R.id.emp_cp_verified);
        tvSize = v.findViewById(R.id.emp_cp_size);
        tvIndustry = v.findViewById(R.id.emp_cp_industry);
        tvYear = v.findViewById(R.id.emp_cp_year);
        tvTax = v.findViewById(R.id.emp_cp_tax);
        tvWeb = v.findViewById(R.id.emp_cp_web);
        tvAddress = v.findViewById(R.id.emp_cp_address);
        tvDesc = v.findViewById(R.id.emp_cp_desc);
        tvBenefits = v.findViewById(R.id.emp_cp_benefits);

        View.OnClickListener edit = x -> startActivity(new Intent(requireContext(), CompanyEditActivity.class));
        v.findViewById(R.id.emp_cp_edit).setOnClickListener(edit);
        v.findViewById(R.id.emp_cp_btn_edit).setOnClickListener(edit);
        v.findViewById(R.id.emp_cp_btn_map).setOnClickListener(x -> {
            if (company != null) {
                EmpUi.openMap(requireActivity(), company.latitude, company.longitude,
                        company.getDisplayName(), company.address);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        String owner = SessionManager.getOwnerId(requireContext());
        company = EmployerRepository.get(requireContext()).getOrCreateCompany(owner);
        bind(company);
        EmployerSync.refresh(requireContext(), false, () -> {
            if (isAdded()) {
                company = EmployerRepository.get(requireContext()).getOrCreateCompany(owner);
                bind(company);
            }
        });
    }

    private static String orDash(String s) {
        return s == null || s.trim().isEmpty() ? "Chưa cập nhật" : s;
    }

    private void bind(Company c) {
        tvName.setText(c.name.isEmpty() ? "Chưa đặt tên công ty" : c.name);
        tvShort.setText(c.shortName);
        tvVerified.setVisibility(c.verified ? View.VISIBLE : View.GONE);
        tvSize.setText(orDash(c.size));
        tvIndustry.setText(orDash(c.industry));
        tvYear.setText(c.foundedYear > 0 ? String.valueOf(c.foundedYear) : "—");
        tvTax.setText("Mã số thuế: " + orDash(c.taxCode));
        tvWeb.setText("Website: " + orDash(c.website));
        tvAddress.setText("Địa chỉ: " + orDash(c.address));
        tvDesc.setText(orDash(c.description));

        String[] items = c.benefits.split("\n");
        StringBuilder sb = new StringBuilder();
        for (String it : items) {
            if (!it.trim().isEmpty()) sb.append("• ").append(it.trim()).append("\n");
        }
        tvBenefits.setText(sb.length() == 0 ? "Chưa cập nhật" : sb.toString().trim());

        EmpUi.loadImage(requireContext(), ivCover, c.coverUri, 1080);
        EmpUi.loadImage(requireContext(), ivLogo, c.logoUri, 320);
    }
}
