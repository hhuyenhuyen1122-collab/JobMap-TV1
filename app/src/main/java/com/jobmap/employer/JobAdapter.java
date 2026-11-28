package com.jobmap.employer;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.PopupMenu;
import android.widget.TextView;

import com.jobmap.R;
import com.jobmap.core.model.Job;

import java.util.List;

/** ListView + BaseAdapter + item_layout cho danh sách tin tuyển dụng. */
public class JobAdapter extends BaseAdapter {

    private final Activity activity;
    private final LayoutInflater inflater;
    private final Runnable onChanged;   // gọi lại khi dữ liệu đổi (đóng / xóa tin) để màn hình nạp lại
    private List<Job> data;

    public JobAdapter(Activity activity, List<Job> data, Runnable onChanged) {
        this.activity = activity;
        this.inflater = LayoutInflater.from(activity);
        this.data = data;
        this.onChanged = onChanged;
    }

    public void setData(List<Job> data) {
        this.data = data;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return data.size();
    }

    @Override
    public Job getItem(int position) {
        return data.get(position);
    }

    @Override
    public long getItemId(int position) {
        return data.get(position).id;
    }

    private static class Holder {
        TextView status, code, more, title, type, location, salary, apps, newCount, views, deadline, btnApps;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder h;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.emp_item_job, parent, false);
            h = new Holder();
            h.status = convertView.findViewById(R.id.emp_it_job_status);
            h.code = convertView.findViewById(R.id.emp_it_job_code);
            h.more = convertView.findViewById(R.id.emp_it_job_more);
            h.title = convertView.findViewById(R.id.emp_it_job_title);
            h.type = convertView.findViewById(R.id.emp_it_job_type);
            h.location = convertView.findViewById(R.id.emp_it_job_location);
            h.salary = convertView.findViewById(R.id.emp_it_job_salary);
            h.apps = convertView.findViewById(R.id.emp_it_job_apps);
            h.newCount = convertView.findViewById(R.id.emp_it_job_new);
            h.views = convertView.findViewById(R.id.emp_it_job_views);
            h.deadline = convertView.findViewById(R.id.emp_it_job_deadline);
            h.btnApps = convertView.findViewById(R.id.emp_it_job_btn_apps);
            convertView.setTag(h);
        } else {
            h = (Holder) convertView.getTag();
        }

        final Job job = data.get(position);
        EmpUi.applyJobBadge(h.status, job);
        h.code.setText("Mã: #" + job.code);
        h.title.setText(job.title);
        h.type.setText(job.jobType);
        h.location.setText("📍 " + EmpUi.shortPlace(job.address));
        h.salary.setText(job.getSalaryText());
        h.apps.setText(String.valueOf(job.applicantCount));
        h.newCount.setText(String.valueOf(job.newCount));
        h.views.setText(String.valueOf(job.views));
        h.btnApps.setText("Xem ứng viên (" + job.applicantCount + ")");

        if (Job.DRAFT.equals(job.status)) {
            h.deadline.setText("Chưa đăng");
        } else if (Job.CLOSED.equals(job.status)) {
            h.deadline.setText("Đã đóng tin");
        } else {
            int left = job.getDaysLeft();
            h.deadline.setText(left < 0 ? "Đã hết hạn (" + EmpUi.formatDate(job.deadline) + ")"
                    : "⏰ Còn " + left + " ngày (" + EmpUi.formatDate(job.deadline) + ")");
        }

        convertView.setOnClickListener(v -> JobActions.openDetail(activity, job.id));
        h.btnApps.setOnClickListener(v -> JobActions.openApplicants(activity, job.id));
        h.more.setOnClickListener(v -> showMenu(v, job));
        return convertView;
    }

    private void showMenu(View anchor, final Job job) {
        PopupMenu pm = new PopupMenu(activity, anchor);
        pm.getMenu().add(0, 1, 0, "Xem ứng viên");
        pm.getMenu().add(0, 2, 1, "Sửa tin");
        String toggle = Job.OPEN.equals(job.status) ? "Đóng tin" : (Job.DRAFT.equals(job.status) ? "Đăng tin" : "Mở lại tin");
        pm.getMenu().add(0, 3, 2, toggle);
        pm.getMenu().add(0, 4, 3, "Xóa tin");
        pm.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    JobActions.openApplicants(activity, job.id);
                    break;
                case 2:
                    JobActions.edit(activity, job.id);
                    break;
                case 3:
                    JobActions.toggleOpen(activity, job, onChanged);
                    break;
                case 4:
                    JobActions.confirmDelete(activity, job, onChanged);
                    break;
            }
            return true;
        });
        pm.show();
    }
}
