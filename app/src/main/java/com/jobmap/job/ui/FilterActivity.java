package com.jobmap.job.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.jobmap.R;
import com.jobmap.job.data.JobRepository;
import com.jobmap.job.model.Job;
import com.jobmap.job.model.JobFilter;
import com.jobmap.job.model.PageResponse;
import com.jobmap.map.LocationHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình Bộ lọc tìm kiếm. Nhận JobFilter hiện tại qua Intent, trả JobFilter mới qua setResult.
 * Số việc phù hợp trên nút "Áp dụng" được cập nhật mỗi khi đổi điều kiện.
 */
public class FilterActivity extends AppCompatActivity {
    public static final String EXTRA_FILTER = "filter";
    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";

    private static final String[][] RADIUS = {{"2 km", "2"}, {"5 km", "5"}, {"10 km", "10"}, {"15 km", "15"}, {"Toàn thành phố", "0"}};
    private static final String[] AREAS = {"Quận 1", "Quận 3", "TP. Thủ Đức", "Bình Thạnh"};
    private static final String[][] SALARY = {{"Tất cả", JobFilter.SALARY_ALL}, {"Dưới 10 triệu", JobFilter.SALARY_UNDER_10},
            {"10 - 15 triệu", JobFilter.SALARY_10_15}, {"15 - 25 triệu", JobFilter.SALARY_15_25},
            {"25 - 40 triệu", JobFilter.SALARY_25_40}, {"Trên 40 triệu", JobFilter.SALARY_OVER_40},
            {"Thỏa thuận", JobFilter.SALARY_NEGOTIABLE}};
    private static final String[][] EXPERIENCE = {{"Chưa có kinh nghiệm / Sinh viên", "NONE"}, {"Dưới 1 năm", "UNDER_1"},
            {"1 - 3 năm", "1_TO_3"}, {"3 - 5 năm", "3_TO_5"}, {"Quản lý / Trưởng nhóm", "MANAGER"}};
    private static final String[][] WORK_MODE = {{"Toàn thời gian", "FULL_TIME"}, {"Bán thời gian", "PART_TIME"},
            {"Linh hoạt (Hybrid)", "HYBRID"}, {"Làm từ xa (Remote)", "REMOTE"}};
    private static final String[] INDUSTRIES = {"Công nghệ thông tin", "Marketing", "Thiết kế UI/UX", "Kinh doanh",
            "Kế toán", "Nhân sự"};

    private final JobRepository repository = new JobRepository();
    private JobFilter filter;
    private double lat, lng;

    private SeekBar seekRadius;
    private TextView tvRadiusValue, tvIndustryCount;
    private ChipGroup groupRadius, groupArea, groupSalary, groupIndustry;
    private LinearLayout layoutExperience;
    private GridLayout gridWorkMode;
    private MaterialButton btnApply;
    private double radiusKm;
    private final List<String> selectedIndustries = new ArrayList<>();
    private final List<CheckBox> experienceBoxes = new ArrayList<>();
    private final List<CheckBox> workModeBoxes = new ArrayList<>();
    private int requestSeq = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_filter);

        Object extra = getIntent().getSerializableExtra(EXTRA_FILTER);
        filter = extra instanceof JobFilter ? ((JobFilter) extra).copy() : new JobFilter();
        lat = getIntent().getDoubleExtra(EXTRA_LAT, LocationHelper.DEFAULT_LAT);
        lng = getIntent().getDoubleExtra(EXTRA_LNG, LocationHelper.DEFAULT_LNG);
        radiusKm = filter.getRadiusKm() > 0 ? filter.getRadiusKm() : 5;
        selectedIndustries.addAll(filter.getIndustries());

        seekRadius = findViewById(R.id.seekRadius);
        tvRadiusValue = findViewById(R.id.tvRadiusValue);
        tvIndustryCount = findViewById(R.id.tvIndustryCount);
        groupRadius = findViewById(R.id.groupRadius);
        groupArea = findViewById(R.id.groupArea);
        groupSalary = findViewById(R.id.groupSalary);
        groupIndustry = findViewById(R.id.groupIndustry);
        layoutExperience = findViewById(R.id.layoutExperience);
        gridWorkMode = findViewById(R.id.gridWorkMode);
        btnApply = findViewById(R.id.btnApply);

        buildRadius();
        buildArea();
        buildSalary();
        buildCheckRows();
        buildIndustries();

        findViewById(R.id.btnClose).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnReset).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resetAll(); }
        });
        btnApply.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent data = new Intent();
                data.putExtra(EXTRA_FILTER, collect());
                setResult(RESULT_OK, data);
                finish();
            }
        });
        refreshCount();
    }

    // ---------------- Xây giao diện ----------------

    private final Runnable onChange = new Runnable() {
        @Override public void run() { refreshCount(); }
    };

    private void buildRadius() {
        boolean allCity = filter.getRadiusKm() == 0;
        for (String[] r : RADIUS) {
            boolean selected = allCity ? "0".equals(r[1]) : r[1].equals(String.valueOf((int) radiusKm));
            ChipUtils.selectableChip(groupRadius, r[0], r[1], selected, false, new Runnable() {
                @Override public void run() {
                    String key = ChipUtils.selectedKey(groupRadius, "5");
                    radiusKm = Double.parseDouble(key);
                    if (radiusKm > 0) seekRadius.setProgress((int) radiusKm - 1);
                    showRadiusValue();
                    refreshCount();
                }
            });
        }
        seekRadius.setProgress((int) Math.max(1, radiusKm) - 1);
        seekRadius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                radiusKm = progress + 1;
                for (int i = 0; i < groupRadius.getChildCount(); i++) {   // bỏ chọn chip vì đang kéo tự do
                    groupRadius.getChildAt(i).setSelected(false);
                }
                showRadiusValue();
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override public void onStopTrackingTouch(SeekBar seekBar) { refreshCount(); }
        });
        showRadiusValue();
    }

    private void showRadiusValue() {
        tvRadiusValue.setText(radiusKm > 0 ? ((int) radiusKm) + " km" : "Toàn thành phố");
    }

    private void buildArea() {
        for (String area : AREAS) {
            ChipUtils.selectableChip(groupArea, area, area, area.equals(filter.getArea()), false, onChange);
        }
    }

    private void buildSalary() {
        for (String[] s : SALARY) {
            ChipUtils.selectableChip(groupSalary, s[0], s[1], s[1].equals(filter.getSalaryKey()), false, onChange);
        }
    }

    /** Dòng có nhãn bên trái, ô tick bên phải; chạm cả dòng để bật/tắt. */
    private CheckBox addCheckRow(ViewGroup parent, String label, String key, boolean checked) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(14);
        tv.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.jm_text_primary));
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final CheckBox box = new CheckBox(this);
        box.setChecked(checked);
        box.setTag(key);
        box.setButtonTintList(android.content.res.ColorStateList.valueOf(androidx.core.content.ContextCompat.getColor(this, R.color.jm_primary_dark)));
        box.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean isChecked) { refreshCount(); }
        });
        row.addView(box);
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { box.toggle(); }
        });
        parent.addView(row);
        return box;
    }

    private void buildCheckRows() {
        for (String[] e : EXPERIENCE) {
            experienceBoxes.add(addCheckRow(layoutExperience, e[0], e[1], filter.getExperiences().contains(e[1])));
        }
        for (String[] w : WORK_MODE) {
            boolean checked = filter.getJobTypes().contains(w[1]) || filter.getWorkModes().contains(w[1]);
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            workModeBoxes.add(addCheckRow(cell, w[0], w[1], checked));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.rightMargin = ChipUtils.dp(this, 8);
            cell.setLayoutParams(lp);
            gridWorkMode.addView(cell);
        }
    }

    /** Chip ngành đã chọn (nhấn để bỏ) và chip "+ Thêm ngành nghề" mở hộp thoại chọn nhiều. */
    private void buildIndustries() {
        groupIndustry.removeAllViews();
        for (final String name : selectedIndustries) {
            TextView chip = new TextView(this, null, 0, R.style.JM_Chip_Filter);
            chip.setText(name + "  ×");
            chip.setSelected(true);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedIndustries.remove(name);
                    buildIndustries();
                    refreshCount();
                }
            });
            groupIndustry.addView(chip);
        }
        TextView add = new TextView(this, null, 0, R.style.JM_Chip_Filter);
        add.setText("+ Thêm ngành nghề");
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showIndustryDialog(); }
        });
        groupIndustry.addView(add);
        tvIndustryCount.setText(selectedIndustries.isEmpty() ? "" : selectedIndustries.size() + " đã chọn");
    }

    private void showIndustryDialog() {
        final boolean[] checked = new boolean[INDUSTRIES.length];
        for (int i = 0; i < INDUSTRIES.length; i++) checked[i] = selectedIndustries.contains(INDUSTRIES[i]);
        new AlertDialog.Builder(this)
                .setTitle("Chọn ngành nghề")
                .setMultiChoiceItems(INDUSTRIES, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which, boolean isChecked) { checked[which] = isChecked; }
                })
                .setPositiveButton("Xong", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        selectedIndustries.clear();
                        for (int i = 0; i < INDUSTRIES.length; i++) if (checked[i]) selectedIndustries.add(INDUSTRIES[i]);
                        buildIndustries();
                        refreshCount();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // ---------------- Đọc, đặt lại, đếm ----------------

    /** Gom trạng thái giao diện thành JobFilter. */
    private JobFilter collect() {
        JobFilter f = filter.copy();
        String radiusKey = ChipUtils.selectedKey(groupRadius, null);
        f.setRadiusKm("0".equals(radiusKey) ? 0 : radiusKm);
        f.setArea(ChipUtils.selectedKey(groupArea, ""));
        f.setSalaryKey(ChipUtils.selectedKey(groupSalary, JobFilter.SALARY_ALL));
        f.getExperiences().clear();
        for (CheckBox b : experienceBoxes) if (b.isChecked()) f.getExperiences().add((String) b.getTag());
        f.getJobTypes().clear();
        f.getWorkModes().clear();
        for (CheckBox b : workModeBoxes) {
            if (!b.isChecked()) continue;
            String key = (String) b.getTag();
            if ("FULL_TIME".equals(key) || "PART_TIME".equals(key)) f.getJobTypes().add(key);
            else f.getWorkModes().add(key);
        }
        f.getIndustries().clear();
        f.getIndustries().addAll(selectedIndustries);
        return f;
    }

    private void resetAll() {
        filter = new JobFilter();
        radiusKm = 5;
        selectedIndustries.clear();
        groupRadius.removeAllViews();
        groupArea.removeAllViews();
        groupSalary.removeAllViews();
        layoutExperience.removeAllViews();
        gridWorkMode.removeAllViews();
        experienceBoxes.clear();
        workModeBoxes.clear();
        buildRadius();
        buildArea();
        buildSalary();
        buildCheckRows();
        buildIndustries();
        refreshCount();
    }

    /** Hỏi server (hoặc dữ liệu mẫu) có bao nhiêu việc phù hợp rồi ghi lên nút Áp dụng. */
    private void refreshCount() {
        final int seq = ++requestSeq;
        repository.search(collect(), lat, lng, true, 0, new JobRepository.Callback<PageResponse<Job>>() {
            @Override
            public void onSuccess(PageResponse<Job> data) {
                if (seq == requestSeq) btnApply.setText("Áp dụng (" + data.getTotalItems() + " việc làm phù hợp)");
            }

            @Override
            public void onError(String message) {
                if (seq == requestSeq) btnApply.setText("Áp dụng");
            }
        });
    }
}
