package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.language_app.HomeActivity;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.data.HistoryEntry;
import com.example.language_app.data.HistoryStore;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.AuthGate;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;
import com.example.language_app.utils.InputManagerUtil;
import com.example.language_app.utils.ScreenNavigator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lịch Sử Tra Cứu (Search History) Activity.
 *
 * <p>Hiển thị dữ liệu thật do {@link HistoryStore} lưu lại mỗi khi người dùng tra
 * từ, dịch văn bản hoặc nhận diện đồ vật. Bộ lọc Tất cả / Từ vựng / Văn bản / Đồ vật
 * và ô tìm kiếm lọc trực tiếp trên danh sách; các nút điều hướng dưới giữ nguyên.
 */
public class LichSuTraCuu extends BaseActivity {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_WORD = 1;
    private static final int FILTER_TEXT = 2;
    private static final int FILTER_OBJECT = 3;

    private static final int COLOR_INK = 0xFF233D32;
    private static final int COLOR_MUTED = 0xFF758078;
    private static final int COLOR_GREEN = 0xFF347454;

    private static final int[] FILTER_CHIP_IDS = {
            R.id.ruj8pldij4r, R.id.r30nfcukda9b,
            R.id.r9kidd72hru7, R.id.r2gb86hiyda7
    };
    private static final int[] FILTER_LABEL_IDS = {
            R.id.rhoa10eryzr, R.id.rqwrdu01arme,
            R.id.r4zentaco4zd, R.id.rb7c028e4y5
    };

    private final List<HistoryEntry> entries = new ArrayList<>();
    private int filter = FILTER_ALL;
    private String query = "";

    private LinearLayout historyList;
    private TextView summary;
    private TextView clearButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGate.requireAccount(this)) return;
        setContentView(R.layout.activity_lich_su_tra_cuu);
    }

    @Override
    protected void setupUI() {
        historyList = findViewById(R.id.history_list);
        summary = findViewById(R.id.history_summary);
        clearButton = findViewById(R.id.history_clear);

        loadHeaderImages();
        setupSearch();
        setupFilters();
        setupBottomNavigation();

        clearButton.setOnClickListener(view -> confirmClear());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Quay lại từ màn đọc / dịch / nhận diện sẽ thấy ngay lượt tra mới.
        if (historyList != null) reload();
    }

    private void loadHeaderImages() {
        ImageLoaderUtil.loadImage(this, R.drawable.figma_pacd6qx8,
                findViewById(R.id.r2pmsed8nnpb));
        ImageLoaderUtil.loadImage(this, R.drawable.figma_cxv2ejsy,
                findViewById(R.id.rje3z8powgb));
        ImageLoaderUtil.loadImage(this, R.drawable.figma_w14gufx6,
                findViewById(R.id.ra91c2ur1nrg));
    }

    private void setupSearch() {
        InputManagerUtil.setupTextWatcher(this, R.id.rolybtsuw7mc, newValue -> {
            query = newValue == null ? "" : newValue;
            render();
        });
    }

    private void setupFilters() {
        for (int i = 0; i < FILTER_CHIP_IDS.length; i++) {
            final int selected = i;
            View chip = findViewById(FILTER_CHIP_IDS[i]);
            if (chip != null) {
                chip.setOnClickListener(view -> {
                    if (filter == selected) {
                        return;
                    }
                    filter = selected;
                    applyFilterStyles();
                    render();
                });
            }
        }
        applyFilterStyles();
    }

    private void setupBottomNavigation() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.r43t8j2rkcm3,
                () -> ScreenNavigator.switchTab(this, HomeActivity.class));
        buttonConfigs.put(R.id.rt6ip7tocyv,
                () -> ScreenNavigator.switchTab(this, ThuVienBoThe.class));
        buttonConfigs.put(R.id.rdnuknwrpe0j,
                () -> ScreenNavigator.switchTab(this, NhanDienVanBan.class));
        buttonConfigs.put(R.id.rblda5jyx9l9,
                () -> ScreenNavigator.switchTab(this, ProfileActivity.class));
        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void applyFilterStyles() {
        for (int i = 0; i < FILTER_CHIP_IDS.length; i++) {
            boolean selected = i == filter;
            View chip = findViewById(FILTER_CHIP_IDS[i]);
            TextView label = findViewById(FILTER_LABEL_IDS[i]);
            if (chip != null) {
                chip.setBackgroundResource(selected
                        ? R.drawable.cr100be8f0df : R.drawable.cr100bf0ebdd);
            }
            if (label != null) {
                label.setTextColor(selected ? COLOR_GREEN : COLOR_MUTED);
            }
        }
    }

    private void reload() {
        entries.clear();
        entries.addAll(HistoryStore.load(this));
        render();
    }

    private void render() {
        if (historyList == null) {
            return;
        }
        historyList.removeAllViews();

        List<HistoryEntry> visible = filterEntries();
        summary.setText(visible.size() + " lượt tra");
        clearButton.setVisibility(entries.isEmpty() ? View.GONE : View.VISIBLE);

        if (visible.isEmpty()) {
            historyList.addView(buildEmptyState());
            return;
        }

        LinkedHashMap<String, List<HistoryEntry>> groups = new LinkedHashMap<>();
        for (HistoryEntry entry : visible) {
            String label = dayLabel(entry.createdAt);
            List<HistoryEntry> bucket = groups.get(label);
            if (bucket == null) {
                bucket = new ArrayList<>();
                groups.put(label, bucket);
            }
            bucket.add(entry);
        }

        int index = 0;
        for (Map.Entry<String, List<HistoryEntry>> group : groups.entrySet()) {
            historyList.addView(buildGroupHeader(group.getKey(),
                    group.getValue().size(), index == 0));
            for (HistoryEntry entry : group.getValue()) {
                historyList.addView(buildRow(entry));
            }
            index++;
        }
    }

    private List<HistoryEntry> filterEntries() {
        String needle = normalize(query);
        List<HistoryEntry> result = new ArrayList<>();
        for (HistoryEntry entry : entries) {
            if (!matchesType(entry)) {
                continue;
            }
            if (!needle.isEmpty() && !matchesQuery(entry, needle)) {
                continue;
            }
            result.add(entry);
        }
        return result;
    }

    private boolean matchesType(HistoryEntry entry) {
        switch (filter) {
            case FILTER_WORD:
                return HistoryEntry.TYPE_WORD.equals(entry.type);
            case FILTER_TEXT:
                return HistoryEntry.TYPE_TEXT.equals(entry.type);
            case FILTER_OBJECT:
                return HistoryEntry.TYPE_OBJECT.equals(entry.type);
            default:
                return true;
        }
    }

    private boolean matchesQuery(HistoryEntry entry, String needle) {
        String haystack = normalize(entry.title + " " + entry.subtitle + " "
                + entry.detail + " " + entry.context + " " + entry.translation);
        return haystack.contains(needle);
    }

    private View buildGroupHeader(String labelText, int count, boolean first) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(first ? 2 : 14);
        params.bottomMargin = dp(8);
        header.setLayoutParams(params);

        TextView label = new TextView(this);
        label.setText(labelText);
        label.setTextColor(COLOR_INK);
        label.setTextSize(19);
        label.setTypeface(null, Typeface.BOLD);
        header.addView(label);

        View spacer = new View(this);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 0, 1f));

        TextView countView = new TextView(this);
        countView.setText(count + " lượt tra");
        countView.setTextColor(COLOR_GREEN);
        countView.setTextSize(13);
        countView.setTypeface(null, Typeface.BOLD);
        header.addView(countView);
        return header;
    }

    private View buildRow(HistoryEntry entry) {
        View row = getLayoutInflater().inflate(R.layout.item_history_entry, historyList, false);
        TextView badge = row.findViewById(R.id.history_badge);
        TextView title = row.findViewById(R.id.history_title);
        TextView subtitle = row.findViewById(R.id.history_subtitle);
        TextView meta = row.findViewById(R.id.history_meta);

        badge.setText(badgeFor(entry));
        title.setText(entry.title);
        subtitle.setText(subtitleFor(entry));
        meta.setText(typeLabel(entry.type) + " · " + timeLabel(entry.createdAt));

        row.setOnClickListener(view -> openEntry(entry));
        return row;
    }

    private String badgeFor(HistoryEntry entry) {
        if (HistoryEntry.TYPE_TEXT.equals(entry.type)) {
            return "Aa";
        }
        if (HistoryEntry.TYPE_OBJECT.equals(entry.type)) {
            return "ĐV";
        }
        String title = entry.title == null ? "" : entry.title.trim();
        return title.isEmpty() ? "A" : title.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private String subtitleFor(HistoryEntry entry) {
        if (HistoryEntry.TYPE_TEXT.equals(entry.type)) {
            return entry.translation.isEmpty()
                    ? "Chưa có bản dịch" : "→ " + oneLine(entry.translation);
        }
        if (HistoryEntry.TYPE_OBJECT.equals(entry.type)) {
            if (!entry.subtitle.isEmpty()) {
                return oneLine(entry.subtitle);
            }
            return entry.detail.isEmpty() ? "Nhận diện đồ vật" : oneLine(entry.detail);
        }
        String subtitle = join(entry.subtitle, entry.detail);
        return subtitle.isEmpty() ? "Tra từ trong văn bản" : subtitle;
    }

    private View buildEmptyState() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundResource(R.drawable.se3e7ddsw1cr22bffffff);
        card.setPadding(dp(24), dp(28), dp(24), dp(28));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(24);
        card.setLayoutParams(params);

        boolean empty = entries.isEmpty();
        TextView title = new TextView(this);
        title.setText(empty ? "Chưa có lịch sử tra cứu" : "Không tìm thấy kết quả");
        title.setTextColor(COLOR_INK);
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView hint = new TextView(this);
        hint.setText(empty
                ? "Tra từ khi đọc văn bản, dịch một đoạn hoặc nhận diện đồ vật để lưu lại tại đây."
                : "Thử từ khoá khác hoặc chọn bộ lọc “Tất cả”.");
        hint.setTextColor(COLOR_MUTED);
        hint.setTextSize(13);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = dp(6);
        card.addView(hint, hintParams);
        return card;
    }

    private void openEntry(HistoryEntry entry) {
        if (HistoryEntry.TYPE_TEXT.equals(entry.type)) {
            showTextDetail(entry);
        } else if (HistoryEntry.TYPE_OBJECT.equals(entry.type)) {
            showObjectDetail(entry);
        } else {
            openWordSheet(entry);
        }
    }

    /** Mở lại bảng tra từ với đúng từ và câu ngữ cảnh đã lưu. */
    private void openWordSheet(HistoryEntry entry) {
        if (getSupportFragmentManager().isStateSaved()) {
            return;
        }
        WordSheetFragment.newInstance(entry.title, entry.context, -1, "")
                .show(getSupportFragmentManager(), "history_word_sheet");
    }

    private void showTextDetail(HistoryEntry entry) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);

        box.addView(sectionLabel("Văn bản gốc"));
        box.addView(bodyText(entry.title));

        if (!entry.translation.isEmpty()) {
            TextView label = sectionLabel("Bản dịch");
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(14);
            box.addView(label, params);
            box.addView(bodyText(entry.translation));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Văn bản đã dịch")
                .setView(scroll)
                .setPositiveButton("Mở lại", (dialog, which) -> openTextInTranslator(entry))
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void openTextInTranslator(HistoryEntry entry) {
        Intent intent = new Intent(this, VanBanVaBanDich.class);
        intent.putExtra(VanBanVaBanDich.EXTRA_TYPED_TEXT, entry.title);
        startActivity(intent);
    }

    private void showObjectDetail(HistoryEntry entry) {
        String message = entry.detail.isEmpty() ? entry.subtitle : entry.detail;
        if (message.isEmpty()) {
            message = entry.title;
        }
        if (!entry.context.isEmpty()) {
            message = message + "\n\nNguồn: " + entry.context;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(entry.title)
                .setMessage(message)
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void confirmClear() {
        if (entries.isEmpty()) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xoá lịch sử tra cứu?")
                .setMessage("Toàn bộ lịch sử trên thiết bị này sẽ bị xoá. "
                        + "Các bộ thẻ đã lưu không bị ảnh hưởng.")
                .setPositiveButton("Xoá", (dialog, which) -> {
                    HistoryStore.clear(this);
                    reload();
                })
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private TextView sectionLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(COLOR_MUTED);
        label.setTextSize(11);
        label.setTypeface(null, Typeface.BOLD);
        return label;
    }

    private TextView bodyText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(COLOR_INK);
        view.setTextSize(14);
        view.setLineSpacing(dp(4), 1f);
        return view;
    }

    private String typeLabel(String type) {
        if (HistoryEntry.TYPE_TEXT.equals(type)) {
            return "Văn bản";
        }
        if (HistoryEntry.TYPE_OBJECT.equals(type)) {
            return "Đồ vật";
        }
        return "Từ vựng";
    }

    private String dayLabel(long createdAt) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(createdAt);
        if (isSameDay(now, then)) {
            return "Hôm nay";
        }
        now.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(now, then)) {
            return "Hôm qua";
        }
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(new Date(createdAt));
    }

    private static boolean isSameDay(Calendar left, Calendar right) {
        return left.get(Calendar.YEAR) == right.get(Calendar.YEAR)
                && left.get(Calendar.DAY_OF_YEAR) == right.get(Calendar.DAY_OF_YEAR);
    }

    private String timeLabel(long createdAt) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(new Date(createdAt));
    }

    private static String join(String first, String second) {
        String left = first == null ? "" : first.trim();
        String right = second == null ? "" : second.trim();
        if (left.isEmpty()) {
            return right;
        }
        if (right.isEmpty()) {
            return left;
        }
        return left + " · " + right;
    }

    private static String oneLine(String text) {
        return text == null ? "" : text.replaceAll("\\s+", " ").trim();
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }
}
