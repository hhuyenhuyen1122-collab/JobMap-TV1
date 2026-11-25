package com.jobmap.job.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.jobmap.R;
import com.jobmap.job.model.Job;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * ListView có hai loại dòng: tiêu đề nhóm khoảng cách và thẻ việc làm
 * (getViewTypeCount = 2). Thẻ việc làm dùng lại JobAdapter ở chế độ NEARBY.
 */
public class NearbyAdapter extends BaseAdapter {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_JOB = 1;

    private static final double[] LIMITS = {1, 3, 5, 10};
    private static final String[] TITLES = {"< 1 km (Đi bộ 5 - 10 phút)", "1 - 3 km (Đi xe máy 3 - 9 phút)",
            "3 - 5 km (Đi xe máy 9 - 15 phút)", "5 - 10 km (Đi xe máy 15 - 30 phút)"};

    private final LayoutInflater inflater;
    private final JobAdapter jobAdapter;
    /** Mỗi phần tử là String[]{tiêu đề, số việc} (dòng tiêu đề) hoặc Integer (chỉ số job). */
    private final List<Object> rows = new ArrayList<>();

    public NearbyAdapter(Context context, JobAdapter.Listener listener) {
        inflater = LayoutInflater.from(context);
        jobAdapter = new JobAdapter(context, JobAdapter.Mode.NEARBY, listener);
    }

    /** Nhận danh sách đã sắp xếp, chia thành các nhóm theo khoảng cách. */
    public void setJobs(List<Job> jobs) {
        jobAdapter.setJobs(jobs);
        rows.clear();
        for (int b = 0; b < LIMITS.length; b++) {
            double from = b == 0 ? -1 : LIMITS[b - 1];
            List<Integer> indexes = new ArrayList<>();
            for (int i = 0; i < jobs.size(); i++) {
                double d = jobs.get(i).getDistanceKm();
                if (d >= from && d < LIMITS[b]) indexes.add(i);
            }
            if (indexes.isEmpty()) continue;
            rows.add(new String[]{TITLES[b], indexes.size() + " việc làm"});
            rows.addAll(indexes);
        }
        notifyDataSetChanged();
    }

    public void setSavedIds(Set<Long> ids) {
        jobAdapter.setSavedIds(ids);
        notifyDataSetChanged();
    }

    @Override public int getCount() { return rows.size(); }

    @Override public Object getItem(int position) { return rows.get(position); }

    @Override public long getItemId(int position) { return position; }

    @Override public int getViewTypeCount() { return 2; }

    @Override public int getItemViewType(int position) { return rows.get(position) instanceof Integer ? TYPE_JOB : TYPE_HEADER; }

    @Override public boolean isEnabled(int position) { return false; }   // chạm xử lý trong thẻ

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Object row = rows.get(position);
        if (row instanceof Integer) {
            return jobAdapter.getView((Integer) row, convertView, parent);
        }
        if (convertView == null) convertView = inflater.inflate(R.layout.item_nearby_header, parent, false);
        String[] header = (String[]) row;
        ((TextView) convertView.findViewById(R.id.tvGroupTitle)).setText(header[0]);
        ((TextView) convertView.findViewById(R.id.tvGroupCount)).setText(header[1]);
        return convertView;
    }
}
