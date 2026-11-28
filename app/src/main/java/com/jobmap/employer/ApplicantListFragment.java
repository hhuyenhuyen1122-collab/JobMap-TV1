package com.jobmap.employer;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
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

/**
 * Danh sách ứng viên: chọn vị trí tuyển (Spinner), tìm kiếm, lọc theo trạng thái.
 * Dùng cho tab "Ứng viên" (jobId = 0) và cho màn hình "Xem ứng viên" của một tin (jobId > 0).
 */
public class ApplicantListFragment extends Fragment {

    private static final String ARG_JOB_ID = "emp_arg_job_id";
    private static final String[] CHIP_LABELS = {"Tất cả", "Mới nộp", "Đã duyệt", "Phỏng vấn", "Đã tuyển", "Từ chối"};

    public static ApplicantListFragment newInstance(long jobId) {
        ApplicantListFragment f = new ApplicantListFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_JOB_ID, jobId);
        f.setArguments(b);
        return f;
    }

    private long selectedJobId = 0;
    private boolean lockedToJob = false;
    private int chipIndex = 0;
    private String keyword = "";
    private boolean firstSpinnerEvent = true;

    private Spinner spinnerJob;
    private ListView listView;
    private TextView tvCount, tvEmpty;
    private ApplicantAdapter adapter;
    private List<Job> jobs = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        return inflater.inflate(R.layout.emp_fragment_applicants, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        long argJob = getArguments() == null ? 0 : getArguments().getLong(ARG_JOB_ID, 0);
        selectedJobId = argJob;
        lockedToJob = argJob > 0;

        spinnerJob = v.findViewById(R.id.emp_ap_spinner_job);
        listView = v.findViewById(R.id.emp_ap_list);
        tvCount = v.findViewById(R.id.emp_ap_count);
        tvEmpty = v.findViewById(R.id.emp_ap_empty);

        if (lockedToJob) {   // mở từ một tin cụ thể -> có nút quay lại
            View back = v.findViewById(R.id.emp_ap_back);
            back.setVisibility(View.VISIBLE);
            back.setOnClickListener(x -> requireActivity().finish());
        }

        adapter = new ApplicantAdapter(requireActivity(), new ArrayList<Applicant>(), true, this::load);
        listView.setAdapter(adapter);

        EmpUi.buildChips(requireContext(), (LinearLayout) v.findViewById(R.id.emp_ap_chips),
                CHIP_LABELS, chipIndex, index -> {
                    chipIndex = index;
                    load();
                });

        ((EditText) v.findViewById(R.id.emp_ap_search)).addTextChangedListener(new TextWatcher() {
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

        spinnerJob.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedJobId = position == 0 ? 0 : jobs.get(position - 1).id;
                load();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadJobSpinner();
        load();
        EmployerSync.refresh(requireContext(), false, () -> {
            if (isAdded()) {
                reloadJobSpinner();
                load();
            }
        });
    }

    /** Nạp lại danh sách vị trí tuyển, giữ nguyên lựa chọn hiện tại. */
    private void reloadJobSpinner() {
        String owner = SessionManager.getOwnerId(requireContext());
        jobs = EmployerRepository.get(requireContext()).getJobs(owner, null, null);
        List<String> names = new ArrayList<>();
        names.add("Tất cả vị trí");
        int select = 0;
        for (int i = 0; i < jobs.size(); i++) {
            Job j = jobs.get(i);
            names.add(j.title + " (" + j.applicantCount + ")");
            if (j.id == selectedJobId) select = i + 1;
        }
        ArrayAdapter<String> sa = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, names);
        sa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerJob.setAdapter(sa);
        spinnerJob.setSelection(select);
    }

    private void load() {
        if (!isAdded()) return;
        String owner = SessionManager.getOwnerId(requireContext());
        String status = chipIndex == 0 ? null : Applicant.ALL[chipIndex - 1];
        List<Applicant> list = EmployerRepository.get(requireContext())
                .getApplicants(owner, selectedJobId, status, keyword);
        adapter.setData(list, selectedJobId == 0);
        tvCount.setText("Hiển thị " + list.size() + " ứng viên");
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
