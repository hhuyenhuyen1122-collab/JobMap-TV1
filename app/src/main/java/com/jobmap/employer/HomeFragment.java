package com.jobmap.employer;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jobmap.MainActivity;
import com.jobmap.R;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.model.Company;
import com.jobmap.core.model.Job;

import java.util.List;

/** Tab "Trang chủ": thống kê nhanh, tin đang tuyển, ứng viên vừa nộp. */
public class HomeFragment extends Fragment {

    private TextView tvLogo, tvCompany, tvGreeting, tvJobs, tvNew, tvViews, tvInterview;
    private LinearLayout boxJobs, boxApplicants;
    private TextView emptyJobs, emptyApplicants;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        return inflater.inflate(R.layout.emp_fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        tvLogo = v.findViewById(R.id.emp_home_logo);
        tvCompany = v.findViewById(R.id.emp_home_company);
        tvGreeting = v.findViewById(R.id.emp_home_greeting);
        tvJobs = v.findViewById(R.id.emp_stat_jobs);
        tvNew = v.findViewById(R.id.emp_stat_new);
        tvViews = v.findViewById(R.id.emp_stat_views);
        tvInterview = v.findViewById(R.id.emp_stat_interview);
        boxJobs = v.findViewById(R.id.emp_home_jobs);
        boxApplicants = v.findViewById(R.id.emp_home_applicants);
        emptyJobs = v.findViewById(R.id.emp_home_jobs_empty);
        emptyApplicants = v.findViewById(R.id.emp_home_applicants_empty);

        v.findViewById(R.id.emp_btn_post_job).setOnClickListener(x -> JobActions.create(requireActivity()));
        v.findViewById(R.id.emp_home_see_all_jobs).setOnClickListener(x -> goTab(MainActivity.TAB_EMP_JOBS));
        v.findViewById(R.id.emp_home_see_all_applicants)
                .setOnClickListener(x -> goTab(MainActivity.TAB_EMP_APPLICANTS));
    }

    private void goTab(int tab) {
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).showTab(tab);
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
        EmployerSync.refresh(requireContext(), false, () -> {
            if (isAdded()) load();
        });
    }

    private void load() {
        final Activity act = requireActivity();
        String owner = SessionManager.getOwnerId(act);
        EmployerRepository repo = EmployerRepository.get(act);
        repo.autoCloseExpired(owner);

        Company c = repo.getOrCreateCompany(owner);
        tvCompany.setText(c.getDisplayName());
        tvLogo.setText(EmpUi.initials(c.getDisplayName()));

        int newCount = repo.countApplicants(owner, Applicant.NEW);
        tvGreeting.setText("Hôm nay có " + newCount + " hồ sơ mới đang chờ bạn xem");
        tvJobs.setText(String.valueOf(repo.countJobs(owner, Job.OPEN)));
        tvNew.setText(String.valueOf(newCount));
        tvViews.setText(String.valueOf(repo.sumViews(owner)));
        tvInterview.setText(String.valueOf(repo.countApplicants(owner, Applicant.INTERVIEW)));

        // Tin đang tuyển (tối đa 2)
        List<Job> jobs = repo.getJobs(owner, Job.OPEN, null);
        if (jobs.size() > 2) jobs = jobs.subList(0, 2);
        boxJobs.removeAllViews();
        JobAdapter ja = new JobAdapter(act, jobs, this::load);
        for (int i = 0; i < ja.getCount(); i++) boxJobs.addView(ja.getView(i, null, boxJobs));
        emptyJobs.setVisibility(jobs.isEmpty() ? View.VISIBLE : View.GONE);

        // Ứng viên vừa nộp (tối đa 3)
        List<Applicant> apps = repo.getApplicants(owner, 0, null, null);
        if (apps.size() > 3) apps = apps.subList(0, 3);
        boxApplicants.removeAllViews();
        ApplicantAdapter aa = new ApplicantAdapter(act, apps, true, this::load);
        for (int i = 0; i < aa.getCount(); i++) boxApplicants.addView(aa.getView(i, null, boxApplicants));
        emptyApplicants.setVisibility(apps.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
