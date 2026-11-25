package com.jobmap.job.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.jobmap.R;
import com.jobmap.job.JobFormat;
import com.jobmap.job.model.Job;
import com.jobmap.job.ui.ChipUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Adapter ListView (BaseAdapter) cho thẻ việc làm, tái sử dụng convertView và ViewHolder
 * để cuộn mượt (bài ListView + Adapter). Mode quyết định thẻ hiện những gì, theo Figma.
 */
public class JobAdapter extends BaseAdapter {

    /** Chế độ hiển thị thẻ. */
    public enum Mode {
        HOME,       // Trang chủ: chip % khớp CV, thời gian đi lại, giờ đăng
        RESULT,     // Kết quả tìm kiếm: chip "Phù hợp xx% AI", nút Ứng tuyển nhanh + Xem chi tiết
        NEARBY,     // Việc gần bạn: nút Chỉ đường + Ứng tuyển ngay
        SAVED       // Đã lưu: hạn nộp, nút Ứng tuyển ngay + Chỉ đường
    }

    /** Sự kiện chạm trên thẻ. */
    public interface Listener {
        void onItemClick(Job job);

        void onBookmarkClick(Job job);

        void onPrimaryClick(Job job);

        void onSecondaryClick(Job job);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final List<Job> jobs = new ArrayList<>();
    private final Mode mode;
    private final Listener listener;
    private Set<Long> savedIds = new HashSet<>();

    public JobAdapter(Context context, Mode mode, Listener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.mode = mode;
        this.listener = listener;
    }

    public void setJobs(List<Job> newJobs) {
        jobs.clear();
        jobs.addAll(newJobs);
        notifyDataSetChanged();
    }

    public void addJobs(List<Job> more) {
        jobs.addAll(more);
        notifyDataSetChanged();
    }

    public void setSavedIds(Set<Long> ids) {
        this.savedIds = ids;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return jobs.size(); }

    @Override public Job getItem(int position) { return jobs.get(position); }

    @Override public long getItemId(int position) { return jobs.get(position).getId(); }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder h;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_job_card, parent, false);
            h = new ViewHolder(convertView);
            convertView.setTag(h);
        } else {
            h = (ViewHolder) convertView.getTag();
        }
        bind(h, jobs.get(position));
        return convertView;
    }

    private void bind(ViewHolder h, final Job job) {
        h.tvLogo.setText(JobFormat.initial(job.getCompanyName()));
        h.tvTitle.setText(job.getTitle());
        h.tvCompany.setText(job.getCompanyName());
        h.tvSalary.setText(JobFormat.salary(job));

        // Khoảng cách + địa điểm
        if (job.getDistanceKm() >= 0) {
            String address = job.getAddress() == null ? "" : " • " + job.getAddress();
            h.tvDistance.setText(JobFormat.distanceFromYou(job.getDistanceKm()) + address);
            h.layoutDistance.setVisibility(View.VISIBLE);
        } else {
            h.layoutDistance.setVisibility(View.GONE);
        }

        // Dấu trang
        boolean saved = savedIds.contains(job.getId());
        h.btnBookmark.setImageResource(saved ? R.drawable.jm_ic_bookmark_filled : R.drawable.jm_ic_bookmark);
        h.btnBookmark.setColorFilter(androidx.core.content.ContextCompat.getColor(context, saved ? R.color.jm_primary : R.color.jm_text_secondary));

        // Phần thay đổi theo chế độ
        h.tvMatchTop.setVisibility(View.GONE);
        h.tvMatchInline.setVisibility(View.GONE);
        h.tvTravel.setVisibility(View.GONE);
        h.layoutActions.setVisibility(View.GONE);
        h.tvTime.setText(JobFormat.timeAgo(job.getPostedAt()));

        switch (mode) {
            case HOME:
                if (job.getMatchPercent() > 0) {
                    h.tvMatchInline.setText(job.getMatchPercent() + "% Khớp CV");
                    h.tvMatchInline.setVisibility(View.VISIBLE);
                }
                if (job.getDistanceKm() >= 0) {
                    h.tvTravel.setText(JobFormat.travelTime(job.getDistanceKm()) + " (" + JobFormat.distance(job.getDistanceKm()) + ")");
                    h.tvTravel.setVisibility(View.VISIBLE);
                }
                break;
            case RESULT:
                if (job.getMatchPercent() > 0) {
                    h.tvMatchTop.setText("Phù hợp " + job.getMatchPercent() + "% AI");
                    h.tvMatchTop.setVisibility(View.VISIBLE);
                }
                setActions(h, context.getString(R.string.jm_view_detail), context.getString(R.string.jm_apply_quick));
                break;
            case NEARBY:
                setActions(h, context.getString(R.string.jm_directions), context.getString(R.string.jm_apply_now) + " →");
                break;
            case SAVED:
                h.tvTime.setText(deadlineText(job));
                setActions(h, context.getString(R.string.jm_directions), context.getString(R.string.jm_apply_now));
                break;
        }

        // Tag
        h.layoutTags.removeAllViews();
        int count = 0;
        for (String tag : job.getTags()) {
            if (count++ == 3) break;
            h.layoutTags.addView(ChipUtils.tagChip(context, tag));
        }
        h.layoutTags.setVisibility(job.getTags().isEmpty() ? View.GONE : View.VISIBLE);

        // Sự kiện
        View.OnClickListener onItem = new View.OnClickListener() {
            @Override public void onClick(View v) { listener.onItemClick(job); }
        };
        h.root.setOnClickListener(onItem);
        h.btnBookmark.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listener.onBookmarkClick(job); }
        });
        h.btnPrimary.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listener.onPrimaryClick(job); }
        });
        h.btnSecondary.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listener.onSecondaryClick(job); }
        });
    }

    private void setActions(ViewHolder h, String secondary, String primary) {
        h.btnSecondary.setText(secondary);
        h.btnPrimary.setText(primary);
        h.layoutActions.setVisibility(View.VISIBLE);
    }

    /** "Còn 5 ngày" từ hạn nộp (yyyy-MM-dd). */
    private String deadlineText(Job job) {
        String d = job.getDeadline();
        if (d == null || d.length() < 10) return "";
        try {
            java.util.Date date = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(d.substring(0, 10));
            long days = (date.getTime() - System.currentTimeMillis()) / 86400000L;
            return days < 0 ? "Đã hết hạn" : "Còn " + days + " ngày";
        } catch (java.text.ParseException e) {
            return "";
        }
    }

    /** Giữ tham chiếu view để không gọi findViewById lại mỗi lần cuộn. */
    private static class ViewHolder {
        final View root;
        final TextView tvMatchTop, tvLogo, tvTitle, tvCompany, tvDistance, tvSalary, tvMatchInline, tvTravel, tvTime;
        final ImageView btnBookmark;
        final LinearLayout layoutDistance, layoutTags, layoutActions;
        final MaterialButton btnPrimary, btnSecondary;

        ViewHolder(View v) {
            root = v;
            tvMatchTop = v.findViewById(R.id.tvMatchTop);
            tvLogo = v.findViewById(R.id.tvLogo);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvCompany = v.findViewById(R.id.tvCompany);
            tvDistance = v.findViewById(R.id.tvDistance);
            tvSalary = v.findViewById(R.id.tvSalary);
            tvMatchInline = v.findViewById(R.id.tvMatchInline);
            tvTravel = v.findViewById(R.id.tvTravel);
            tvTime = v.findViewById(R.id.tvTime);
            btnBookmark = v.findViewById(R.id.btnBookmark);
            layoutDistance = v.findViewById(R.id.layoutDistance);
            layoutTags = v.findViewById(R.id.layoutTags);
            layoutActions = v.findViewById(R.id.layoutActions);
            btnPrimary = v.findViewById(R.id.btnPrimary);
            btnSecondary = v.findViewById(R.id.btnSecondary);
        }
    }
}
