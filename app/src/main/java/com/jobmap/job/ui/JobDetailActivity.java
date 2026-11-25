package com.jobmap.job.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.tabs.TabLayout;
import com.jobmap.R;
import com.jobmap.favorite.FavoriteDbHelper;
import com.jobmap.job.JobFormat;
import com.jobmap.job.Navigator;
import com.jobmap.job.data.JobRepository;
import com.jobmap.job.model.Job;
import com.jobmap.map.CompanyLocationActivity;
import com.jobmap.map.LocationHelper;
import com.jobmap.map.LocationRequester;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Chi tiết việc làm. Nhận Job qua Intent (Serializable) để hiện ngay dữ liệu có sẵn,
 * đồng thời gọi API chi tiết để lấy thông tin đầy đủ rồi cập nhật lại màn hình.
 */
public class JobDetailActivity extends AppCompatActivity {
    private final JobRepository repository = new JobRepository();
    private FavoriteDbHelper db;
    private Job job;
    private LocationRequester locationRequester;

    private TextView tvLogo, tvCompany, tvRating, tvTitle, tvMatch, tvMatchDesc, tvAddress, tvDistance;
    private TextView tvContentTitle, tvContentBody;
    private ImageView btnBookmark;
    private GridLayout gridInfo;
    private ChipGroup groupTech;
    private View cardMatch;

    private static final String[] TAB_TITLES = {"Mô tả việc", "Yêu cầu", "Quyền lợi", "Về công ty"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_job_detail);
        db = new FavoriteDbHelper(this);
        locationRequester = new LocationRequester(this, this);

        job = (Job) getIntent().getSerializableExtra(Navigator.EXTRA_JOB);
        if (job == null) {
            finish();
            return;
        }

        tvLogo = findViewById(R.id.tvLogo);
        tvCompany = findViewById(R.id.tvCompany);
        tvRating = findViewById(R.id.tvRating);
        tvTitle = findViewById(R.id.tvTitle);
        tvMatch = findViewById(R.id.tvMatch);
        tvMatchDesc = findViewById(R.id.tvMatchDesc);
        tvAddress = findViewById(R.id.tvAddress);
        tvDistance = findViewById(R.id.tvDistance);
        tvContentTitle = findViewById(R.id.tvContentTitle);
        tvContentBody = findViewById(R.id.tvContentBody);
        btnBookmark = findViewById(R.id.btnBookmark);
        gridInfo = findViewById(R.id.gridInfo);
        groupTech = findViewById(R.id.groupTech);
        cardMatch = findViewById(R.id.cardMatch);

        setupActions();
        setupTabs();
        render();

        // Lấy thông tin đầy đủ từ server sau khi biết vị trí
        locationRequester.request(new LocationHelper.Listener() {
            @Override
            public void onLocation(double lat, double lng, boolean fromGps) {
                repository.detail(job.getId(), lat, lng, new JobRepository.Callback<Job>() {
                    @Override
                    public void onSuccess(Job data) {
                        job = data;
                        render();
                    }

                    @Override
                    public void onError(String message) {
                        Toast.makeText(JobDetailActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void setupActions() {
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnShare).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, job.getTitle() + " - " + job.getCompanyName() + " (" + JobFormat.salary(job) + ")");
                startActivity(Intent.createChooser(send, "Chia sẻ việc làm"));
            }
        });
        btnBookmark.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean saved = db.toggleFavorite(job);
                showBookmark();
                Toast.makeText(JobDetailActivity.this, saved ? "Đã lưu việc làm" : "Đã bỏ lưu", Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btnApply).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Navigator.openApply(JobDetailActivity.this, job); }
        });
        findViewById(R.id.btnMessageHr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Toast.makeText(JobDetailActivity.this, "Nhắn tin HR chưa có trong phạm vi đồ án", Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btnDirections).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Navigator.openDirections(JobDetailActivity.this, job); }
        });
        findViewById(R.id.btnViewCompanyMap).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(JobDetailActivity.this, CompanyLocationActivity.class);
                intent.putExtra(Navigator.EXTRA_JOB, job);
                startActivity(intent);
            }
        });
    }

    private void setupTabs() {
        TabLayout tabs = findViewById(R.id.tabs);
        for (String title : TAB_TITLES) tabs.addTab(tabs.newTab().setText(title));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { showTab(tab.getPosition()); }

            @Override public void onTabUnselected(TabLayout.Tab tab) { }

            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    /** Điền toàn bộ dữ liệu của job lên giao diện. */
    private void render() {
        tvLogo.setText(JobFormat.initial(job.getCompanyName()));
        tvCompany.setText(job.getCompanyName());
        tvRating.setText("★ " + String.format(Locale.US, "%.1f", job.getCompanyRating()));
        tvRating.setVisibility(job.getCompanyRating() > 0 ? View.VISIBLE : View.GONE);
        tvTitle.setText(job.getTitle());
        tvAddress.setText(job.getAddress());
        tvDistance.setText(job.getDistanceKm() >= 0
                ? JobFormat.distanceFromYou(job.getDistanceKm()) + " (" + JobFormat.travelTime(job.getDistanceKm()) + " đi xe)"
                : "Chưa xác định khoảng cách");

        gridInfo.removeAllViews();
        addInfo("Mức lương", JobFormat.salary(job), true);
        addInfo("Kinh nghiệm", JobFormat.experience(job.getExperienceLevel()), false);
        addInfo("Hình thức", JobFormat.jobType(job.getJobType()) + " / " + JobFormat.workMode(job.getWorkMode()), false);
        addInfo("Hạn nộp", formatDeadline(job.getDeadline()), false);

        if (job.getMatchPercent() > 0) {
            cardMatch.setVisibility(View.VISIBLE);
            tvMatch.setText(job.getMatchPercent() + "% Phù hợp");
            tvMatchDesc.setText("Hồ sơ của bạn nổi bật với các kỹ năng: " + join(job.getTags()) + ".");
        } else {
            cardMatch.setVisibility(View.GONE);
        }

        groupTech.removeAllViews();
        for (String tag : job.getTags()) {
            TextView chip = new TextView(this, null, 0, R.style.JM_Chip_Tag);
            chip.setText(tag);
            groupTech.addView(chip);
        }
        showBookmark();
        showTab(0);
    }

    private void addInfo(String label, String value, boolean accent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.jm_bg_card);
        card.setPadding(ChipUtils.dp(this, 10), ChipUtils.dp(this, 10), ChipUtils.dp(this, 10), ChipUtils.dp(this, 10));

        ImageView icon = new ImageView(this);
        icon.setImageResource(accent ? R.drawable.jm_ic_bolt : R.drawable.jm_ic_check);
        icon.setColorFilter(androidx.core.content.ContextCompat.getColor(this, accent ? R.color.jm_salary_text : R.color.jm_primary));
        icon.setBackgroundResource(accent ? R.drawable.jm_bg_icon_tile : R.drawable.jm_bg_chip_tag);
        int pad = ChipUtils.dp(this, 7);
        icon.setPadding(pad, pad, pad, pad);
        card.addView(icon, new LinearLayout.LayoutParams(ChipUtils.dp(this, 36), ChipUtils.dp(this, 36)));

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(11);
        l.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.jm_text_secondary));
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(13);
        v.setTypeface(null, android.graphics.Typeface.BOLD);
        v.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.jm_text_primary));
        text.addView(l);
        text.addView(v);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = ChipUtils.dp(this, 8);
        card.addView(text, tp);

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0;
        lp.setMargins(ChipUtils.dp(this, 4), ChipUtils.dp(this, 4), ChipUtils.dp(this, 4), ChipUtils.dp(this, 4));
        gridInfo.addView(card, lp);
    }

    private void showTab(int position) {
        String body;
        switch (position) {
            case 1: body = bullets(job.getRequirements()); break;
            case 2: body = bullets(job.getBenefits()); break;
            case 3: body = job.getCompanyName() + "\n" + (job.getCompanyAddress() == null ? "" : job.getCompanyAddress()); break;
            default: body = bullets(job.getDescription());
        }
        tvContentTitle.setText(position == 0 ? "Trách nhiệm công việc" : TAB_TITLES[position]);
        tvContentBody.setText(body);
    }

    private void showBookmark() {
        boolean saved = db.isFavorite(job.getId());
        btnBookmark.setImageResource(saved ? R.drawable.jm_ic_bookmark_filled : R.drawable.jm_ic_bookmark);
        btnBookmark.setColorFilter(androidx.core.content.ContextCompat.getColor(this, saved ? R.color.jm_primary : R.color.jm_text_primary));
    }

    private static String bullets(String text) {
        if (text == null || text.isEmpty()) return "Chưa có thông tin.";
        StringBuilder sb = new StringBuilder();
        for (String line : text.split("\n")) {
            if (!line.trim().isEmpty()) sb.append("•  ").append(line.trim()).append("\n");
        }
        return sb.toString().trim();
    }

    private static String join(java.util.List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String v : values) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(v);
        }
        return sb.length() == 0 ? "phù hợp yêu cầu" : sb.toString();
    }

    private static String formatDeadline(String iso) {
        if (iso == null || iso.length() < 10) return "Không giới hạn";
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.substring(0, 10));
            return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(d);
        } catch (ParseException e) {
            return iso;
        }
    }
}
