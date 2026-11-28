package com.jobmap.employer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;

/** Mở hồ sơ công ty thành một màn hình riêng (từ nơi khác trong app): startActivity(new Intent(ctx, CompanyActivity.class)). */
public class CompanyActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.emp_activity_host);
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.emp_container, new CompanyProfileFragment())
                    .commit();
        }
    }
}
