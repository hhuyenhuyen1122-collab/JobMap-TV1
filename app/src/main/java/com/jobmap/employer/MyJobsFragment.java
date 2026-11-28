package com.jobmap.employer;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jobmap.R;
import com.jobmap.core.session.SessionManager;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.model.Job;

import java.util.ArrayList;
import java.util.List;

/** Tab "Tin tuyển": danh sách tin đã đăng, tìm kiếm, lọc theo trạng thái. */
public class MyJobsFragment extends Fragment {

    private static final String[] CHIP_LABELS = {"Tất cả", "Đang tuyển", "Nháp", "Đã đóng"};
    private static final String[] CHIP_STATUS = {null, Job.OPEN, Job.DRAFT, Job.CLOSED};

    private int chipIndex = 0;
    private String keyword = "";
    private JobAdapter adapter;
    private ListView listView;
    private TextView tvEmpty, tvOpen, tvNew, tvTotal;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        return inflater.inflate(R.layout.emp_fragment_jobs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        listView = v.findViewById(R.id.emp_jobs_list);
        tvEmpty = v.findViewById(R.id.emp_jobs_empty);
        tvOpen = v.findViewById(R.id.emp_sum_open);
        tvNew = v.findViewById(R.id.emp_sum_new);
        tvTotal = v.findViewById(R.id.emp_sum_total);

        adapter = new JobAdapter(requireActivity(), new ArrayList<Job>(), this::load);
        listView.setAdapter(adapter);

        EmpUi.buildChips(requireContext(), (LinearLayout) v.findViewById(R.id.emp_jobs_chips),
                CHIP_LABELS, chipIndex, index -> {
                    chipIndex = index;
                    load();
                });

        ((EditText) v.findViewById(R.id.emp_jobs_search)).addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                keyword = s.toString().trim();
                load();
            }
        });

        v.findViewById(R.id.emp_btn_new_job).setOnClickListener(x -> JobActions.create(requireActivity()));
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
        if (!isAdded()) return;
        String owner = SessionManager.getOwnerId(requireContext());
        EmployerRepository repo = EmployerRepository.get(requireContext());
        repo.autoCloseExpired(owner);

        List<Job> jobs = repo.getJobs(owner, CHIP_STATUS[chipIndex], keyword);
        adapter.setData(jobs);
        tvEmpty.setVisibility(jobs.isEmpty() ? View.VISIBLE : View.GONE);

        tvOpen.setText(repo.countJobs(owner, Job.OPEN) + " / " + repo.countJobs(owner, null));
        tvNew.setText(String.valueOf(repo.countApplicants(owner, Applicant.NEW)));
        tvTotal.setText(String.valueOf(repo.countApplicants(owner, null)));
    }
}
