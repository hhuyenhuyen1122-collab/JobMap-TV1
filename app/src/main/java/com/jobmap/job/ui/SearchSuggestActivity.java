package com.jobmap.job.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.ChipGroup;
import com.jobmap.R;
import com.jobmap.favorite.FavoriteDbHelper;
import com.jobmap.job.model.JobFilter;
import com.jobmap.map.LocationHelper;

import java.util.List;

/**
 * Màn hình gợi ý tìm kiếm. Trả về JobFilter qua setResult cho màn hình gọi (Intent + Serializable).
 * Lịch sử tìm kiếm lưu bằng SQLite (FavoriteDbHelper): thêm, xem, xóa một, xóa tất cả.
 */
public class SearchSuggestActivity extends AppCompatActivity {
    public static final String EXTRA_FILTER = "filter";
    public static final String EXTRA_OPEN_MAP = "openMap";

    private static final String[][] RADIUS = {{"1 km", "1"}, {"3 km", "3"}, {"5 km", "5"}, {"10 km", "10"}, {"Tất cả", "0"}};
    private static final String[][] TRENDING = {{"Kỹ sư AI/ML  +48%", "AI"}, {"Android Kotlin", "Android Kotlin"},
            {"Tester/QA", "Tester"}, {"Kế toán tổng hợp  +24%", "Kế toán"}};
    private static final String[][] INDUSTRIES = {{"Công nghệ thông tin", "1,420"}, {"Công nghệ thông tin", "1,420"},
            {"Marketing", "860"}, {"Kinh doanh", "640"}};

    private FavoriteDbHelper db;
    private EditText edtKeyword;
    private LinearLayout layoutRadius;
    private ChipGroup groupHistory;
    private String radiusKey = "5";
    private androidx.activity.result.ActivityResultLauncher<Intent> filterLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_suggest);
        db = new FavoriteDbHelper(this);
        filterLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                new androidx.activity.result.ActivityResultCallback<androidx.activity.result.ActivityResult>() {
                    @Override
                    public void onActivityResult(androidx.activity.result.ActivityResult r) {
                        if (r.getResultCode() == RESULT_OK && r.getData() != null) {
                            JobFilter f = (JobFilter) r.getData().getSerializableExtra(FilterActivity.EXTRA_FILTER);
                            if (f != null) finishWithKeyword(edtKeyword.getText().toString(), false, f);
                        }
                    }
                });

        edtKeyword = findViewById(R.id.edtKeyword);
        layoutRadius = findViewById(R.id.layoutRadius);
        groupHistory = findViewById(R.id.groupHistory);
        ((TextView) findViewById(R.id.tvLocation)).setText(LocationHelper.DEFAULT_LABEL);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnClear).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { edtKeyword.setText(""); }
        });
        findViewById(R.id.btnFilter).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(SearchSuggestActivity.this, FilterActivity.class);
                intent.putExtra(FilterActivity.EXTRA_FILTER, new JobFilter());
                filterLauncher.launch(intent);
            }
        });
        findViewById(R.id.btnClearHistory).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                db.clearSearchHistory();
                showHistory();
            }
        });
        findViewById(R.id.bannerMap).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finishWithKeyword("", true, null); }
        });
        edtKeyword.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    finishWithKeyword(edtKeyword.getText().toString(), false, null);
                    return true;
                }
                return false;
            }
        });

        showRadiusChips();
        showHistory();
        showTrending();
        showIndustries();
    }

    private void showRadiusChips() {
        for (String[] r : RADIUS) {
            TextView chip = ChipUtils.selectableChip(layoutRadius, r[0], r[1], r[1].equals(radiusKey), false,
                    new Runnable() {
                        @Override public void run() { radiusKey = ChipUtils.selectedKey(layoutRadius, "5"); }
                    });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ChipUtils.dp(this, 8);
            chip.setLayoutParams(lp);
        }
    }

    /** Mỗi chip lịch sử gồm nhãn (chạm để tìm lại) và nút x (xóa khỏi lịch sử). */
    private void showHistory() {
        groupHistory.removeAllViews();
        List<String> recent = db.getRecentSearches(8);
        for (final String keyword : recent) {
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(android.view.Gravity.CENTER_VERTICAL);
            chip.setBackgroundResource(R.drawable.jm_bg_chip_filter_normal);
            chip.setPadding(ChipUtils.dp(this, 14), ChipUtils.dp(this, 6), ChipUtils.dp(this, 8), ChipUtils.dp(this, 6));

            TextView label = new TextView(this);
            label.setText(keyword);
            label.setTextSize(12);
            label.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.jm_text_primary));
            label.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { finishWithKeyword(keyword, false, null); }
            });
            chip.addView(label);

            ImageView close = new ImageView(this);
            close.setImageResource(R.drawable.jm_ic_close);
            close.setColorFilter(androidx.core.content.ContextCompat.getColor(this, R.color.jm_text_secondary));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ChipUtils.dp(this, 18), ChipUtils.dp(this, 18));
            lp.leftMargin = ChipUtils.dp(this, 6);
            close.setLayoutParams(lp);
            close.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    db.deleteSearch(keyword);
                    showHistory();
                }
            });
            chip.addView(close);
            groupHistory.addView(chip);
        }
        findViewById(R.id.btnClearHistory).setVisibility(recent.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showTrending() {
        ChipGroup group = findViewById(R.id.groupTrending);
        for (final String[] t : TRENDING) {
            TextView chip = new TextView(this, null, 0, R.style.JM_Chip_Filter);
            chip.setText(t[0]);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { finishWithKeyword(t[1], false, null); }
            });
            group.addView(chip);
        }
    }

    private void showIndustries() {
        GridLayout grid = findViewById(R.id.gridIndustries);
        for (final String[] item : INDUSTRIES) {
            TextView card = new TextView(this);
            card.setText(item[0] + "\n" + item[1] + " việc làm  →");
            card.setTextSize(13);
            card.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.jm_text_primary));
            card.setBackgroundResource(R.drawable.jm_bg_card);
            card.setPadding(ChipUtils.dp(this, 12), ChipUtils.dp(this, 12), ChipUtils.dp(this, 12), ChipUtils.dp(this, 12));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.setMargins(0, 0, ChipUtils.dp(this, 8), ChipUtils.dp(this, 8));
            card.setLayoutParams(lp);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    JobFilter f = new JobFilter();
                    f.getIndustries().add(item[0]);
                    finishWithKeyword("", false, f);
                }
            });
            grid.addView(card);
        }
    }

    /** Lưu từ khóa vào lịch sử rồi trả bộ lọc về màn hình gọi. */
    private void finishWithKeyword(String keyword, boolean openMap, JobFilter base) {
        JobFilter f = base == null ? new JobFilter() : base;
        f.setKeyword(keyword);
        f.setRadiusKm(Double.parseDouble(radiusKey));
        db.saveSearch(keyword);
        Intent data = new Intent();
        data.putExtra(EXTRA_FILTER, f);
        data.putExtra(EXTRA_OPEN_MAP, openMap);
        setResult(RESULT_OK, data);
        finish();
    }
}
