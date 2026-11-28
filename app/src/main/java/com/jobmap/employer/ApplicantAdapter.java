package com.jobmap.employer;

import android.app.Activity;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.jobmap.R;
import com.jobmap.core.model.Applicant;

import java.util.List;

/** ListView + BaseAdapter + item_layout cho danh sách ứng viên. */
public class ApplicantAdapter extends BaseAdapter {

    private final Activity activity;
    private final LayoutInflater inflater;
    private final Runnable onChanged;
    private List<Applicant> data;
    private boolean showJobTitle;

    public ApplicantAdapter(Activity activity, List<Applicant> data, boolean showJobTitle, Runnable onChanged) {
        this.activity = activity;
        this.inflater = LayoutInflater.from(activity);
        this.data = data;
        this.showJobTitle = showJobTitle;
        this.onChanged = onChanged;
    }

    public void setData(List<Applicant> data, boolean showJobTitle) {
        this.data = data;
        this.showJobTitle = showJobTitle;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return data.size();
    }

    @Override
    public Applicant getItem(int position) {
        return data.get(position);
    }

    @Override
    public long getItemId(int position) {
        return data.get(position).id;
    }

    private static class Holder {
        TextView avatar, name, position, time, badge, job, info, salary, interview, skills, ai;
        TextView btnCv, btnStatus, btnCall, btnMail;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder h;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.emp_item_applicant, parent, false);
            h = new Holder();
            h.avatar = convertView.findViewById(R.id.emp_it_ap_avatar);
            h.name = convertView.findViewById(R.id.emp_it_ap_name);
            h.position = convertView.findViewById(R.id.emp_it_ap_position);
            h.time = convertView.findViewById(R.id.emp_it_ap_time);
            h.badge = convertView.findViewById(R.id.emp_it_ap_badge);
            h.job = convertView.findViewById(R.id.emp_it_ap_job);
            h.info = convertView.findViewById(R.id.emp_it_ap_info);
            h.salary = convertView.findViewById(R.id.emp_it_ap_salary);
            h.interview = convertView.findViewById(R.id.emp_it_ap_interview);
            h.skills = convertView.findViewById(R.id.emp_it_ap_skills);
            h.ai = convertView.findViewById(R.id.emp_it_ap_ai);
            h.btnCv = convertView.findViewById(R.id.emp_it_ap_btn_cv);
            h.btnStatus = convertView.findViewById(R.id.emp_it_ap_btn_status);
            h.btnCall = convertView.findViewById(R.id.emp_it_ap_btn_call);
            h.btnMail = convertView.findViewById(R.id.emp_it_ap_btn_mail);
            convertView.setTag(h);
        } else {
            h = (Holder) convertView.getTag();
        }

        final Applicant a = data.get(position);
        h.avatar.setText(EmpUi.initials(a.name));
        h.name.setText(a.name);
        h.position.setText(a.title);
        h.time.setText("🕒 " + EmpUi.timeAgo(a.appliedAt));
        EmpUi.applyApplicantBadge(h.badge, a.status);

        if (showJobTitle && a.jobTitle != null && !a.jobTitle.isEmpty()) {
            h.job.setVisibility(View.VISIBLE);
            h.job.setText("Ứng tuyển: " + a.jobTitle);
        } else {
            h.job.setVisibility(View.GONE);
        }

        h.info.setText("🎓 " + a.education + " • " + EmpUi.formatYears(a.experienceYears) + " kinh nghiệm");
        h.salary.setText("Mức lương mong muốn: " + a.expectedSalary + " triệu VNĐ");

        if (Applicant.INTERVIEW.equals(a.status) && a.interviewTime != null && !a.interviewTime.isEmpty()) {
            h.interview.setVisibility(View.VISIBLE);
            h.interview.setText("📅 Lịch phỏng vấn: " + a.interviewTime);
        } else {
            h.interview.setVisibility(View.GONE);
        }

        h.skills.setText(a.skills == null || a.skills.isEmpty() ? "" : a.skills.replace(",", "  ·  "));
        h.ai.setText("✨ Độ phù hợp AI: " + a.aiScore + "%");

        convertView.setOnClickListener(v -> openDetail(a));
        h.btnCv.setOnClickListener(v -> EmpUi.viewCv(activity, a));
        h.btnStatus.setOnClickListener(v -> EmpUi.showStatusDialog(activity, a, onChanged));
        h.btnCall.setOnClickListener(v -> EmpUi.dial(activity, a.phone));
        h.btnMail.setOnClickListener(v -> EmpUi.mail(activity, a.email));
        return convertView;
    }

    private void openDetail(Applicant a) {
        Intent i = new Intent(activity, ApplicantDetailActivity.class);
        i.putExtra(ApplicantDetailActivity.EXTRA_APPLICANT_ID, a.id);
        activity.startActivity(i);
    }
}
