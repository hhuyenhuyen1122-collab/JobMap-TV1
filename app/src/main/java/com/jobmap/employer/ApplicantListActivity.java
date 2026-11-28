package com.jobmap.employer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.R;

/** Activity mỏng chứa ApplicantListFragment cho một tin cụ thể ("Xem ứng viên"). */
public class ApplicantListActivity extends AppCompatActivity {

    public static final String EXTRA_JOB_ID = "emp_extra_job_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.emp_activity_host);
        if (savedInstanceState == null) {
            long jobId = getIntent().getLongExtra(EXTRA_JOB_ID, 0);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.emp_container, ApplicantListFragment.newInstance(jobId))
                    .commit();
        }
    }
}
