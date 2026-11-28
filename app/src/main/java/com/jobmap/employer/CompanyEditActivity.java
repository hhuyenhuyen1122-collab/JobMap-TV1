package com.jobmap.employer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Company;

/** Chỉnh sửa hồ sơ công ty: thông tin cơ bản, địa chỉ/tọa độ, giới thiệu, phúc lợi, logo và ảnh bìa. */
public class CompanyEditActivity extends AppCompatActivity {

    private Company company;
    private EditText etName, etShort, etTax, etYear, etWeb, etAddress, etLat, etLng, etDesc, etBenefits;
    private Spinner spIndustry, spSize;
    private ImageView ivLogo, ivCover;
    private String logoUri = "", coverUri = "";

    // Chọn ảnh bằng Storage Access Framework (ContentResolver / content://)
    private final ActivityResultLauncher<String[]> pickLogo =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> onImagePicked(uri, true));
    private final ActivityResultLauncher<String[]> pickCover =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> onImagePicked(uri, false));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.emp_activity_company_edit);

        etName = findViewById(R.id.emp_ce_name);
        etShort = findViewById(R.id.emp_ce_short);
        etTax = findViewById(R.id.emp_ce_tax);
        etYear = findViewById(R.id.emp_ce_year);
        etWeb = findViewById(R.id.emp_ce_web);
        etAddress = findViewById(R.id.emp_ce_address);
        etLat = findViewById(R.id.emp_ce_lat);
        etLng = findViewById(R.id.emp_ce_lng);
        etDesc = findViewById(R.id.emp_ce_desc);
        etBenefits = findViewById(R.id.emp_ce_benefits);
        spIndustry = findViewById(R.id.emp_ce_industry);
        spSize = findViewById(R.id.emp_ce_size);
        ivLogo = findViewById(R.id.emp_ce_logo);
        ivCover = findViewById(R.id.emp_ce_cover);

        spIndustry.setAdapter(spinnerAdapter(EmpUi.CATEGORIES));
        spSize.setAdapter(spinnerAdapter(EmpUi.COMPANY_SIZES));

        company = EmployerRepository.get(this).getOrCreateCompany(SessionManager.getOwnerId(this));
        fill(company);

        findViewById(R.id.emp_ce_back).setOnClickListener(v -> finish());
        findViewById(R.id.emp_ce_btn_cancel).setOnClickListener(v -> finish());
        findViewById(R.id.emp_ce_save).setOnClickListener(v -> save());
        findViewById(R.id.emp_ce_btn_save).setOnClickListener(v -> save());
        findViewById(R.id.emp_ce_btn_logo).setOnClickListener(v -> pickLogo.launch(new String[]{"image/*"}));
        findViewById(R.id.emp_ce_btn_cover).setOnClickListener(v -> pickCover.launch(new String[]{"image/*"}));
        findViewById(R.id.emp_ce_btn_map).setOnClickListener(v -> EmpUi.openMap(this,
                EmpUi.parseDouble(etLat.getText().toString(), 0), EmpUi.parseDouble(etLng.getText().toString(), 0),
                etShort.getText().toString(), etAddress.getText().toString()));
    }

    private ArrayAdapter<String> spinnerAdapter(String[] items) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    private static int indexOf(String[] arr, String value) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(value)) return i;
        return 0;
    }

    private void fill(Company c) {
        etName.setText(c.name);
        etShort.setText(c.shortName);
        etTax.setText(c.taxCode);
        if (c.verified) {   // MST đã xác thực thì khóa
            etTax.setEnabled(false);
            ((TextView) findViewById(R.id.emp_ce_tax_note)).setVisibility(android.view.View.VISIBLE);
        }
        etYear.setText(c.foundedYear > 0 ? String.valueOf(c.foundedYear) : "");
        etWeb.setText(c.website);
        etAddress.setText(c.address);
        etLat.setText(c.latitude != 0 ? String.valueOf(c.latitude) : "");
        etLng.setText(c.longitude != 0 ? String.valueOf(c.longitude) : "");
        etDesc.setText(c.description);
        etBenefits.setText(c.benefits);
        spIndustry.setSelection(indexOf(EmpUi.CATEGORIES, c.industry));
        spSize.setSelection(indexOf(EmpUi.COMPANY_SIZES, c.size));
        logoUri = c.logoUri;
        coverUri = c.coverUri;
        EmpUi.loadImage(this, ivLogo, logoUri, 320);
        EmpUi.loadImage(this, ivCover, coverUri, 1080);
    }

    private void onImagePicked(Uri uri, boolean isLogo) {
        if (uri == null) return;
        try {   // giữ quyền đọc ảnh sau khi thoát app
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
        }
        if (isLogo) {
            logoUri = uri.toString();
            EmpUi.loadImage(this, ivLogo, logoUri, 320);
        } else {
            coverUri = uri.toString();
            EmpUi.loadImage(this, ivCover, coverUri, 1080);
        }
    }

    private void save() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            etName.setError("Vui lòng nhập tên công ty");
            etName.requestFocus();
            return;
        }
        int year = EmpUi.parseInt(etYear.getText().toString(), 0);
        if (year != 0 && (year < 1800 || year > java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))) {
            etYear.setError("Năm thành lập không hợp lệ");
            etYear.requestFocus();
            return;
        }
        company.name = name;
        company.shortName = etShort.getText().toString().trim();
        if (!company.verified) company.taxCode = etTax.getText().toString().trim();
        company.industry = EmpUi.CATEGORIES[spIndustry.getSelectedItemPosition()];
        company.size = EmpUi.COMPANY_SIZES[spSize.getSelectedItemPosition()];
        company.foundedYear = year;
        company.website = etWeb.getText().toString().trim();
        company.address = etAddress.getText().toString().trim();
        company.latitude = EmpUi.parseDouble(etLat.getText().toString(), 0);
        company.longitude = EmpUi.parseDouble(etLng.getText().toString(), 0);
        company.description = etDesc.getText().toString().trim();
        company.benefits = etBenefits.getText().toString().trim();
        company.logoUri = logoUri;
        company.coverUri = coverUri;

        EmployerRepository.get(this).updateCompany(company);
        EmpUi.toast(this, "Đã lưu hồ sơ công ty");
        finish();
    }
}
