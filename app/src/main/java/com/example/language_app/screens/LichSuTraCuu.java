package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import com.example.language_app.AppDialog;
import com.example.language_app.HomeActivity;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.data.HistoryEntry;
import com.example.language_app.data.HistoryStore;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.InputManagerUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lịch Sử Tra Cứu (Search &amp; Scan History) Activity.
 *
 * <p>Hiển thị lịch sử thật từ {@link HistoryStore} (từ vựng đã tra, đoạn văn đã quét/gõ,
 * đồ vật đã nhận diện), hỗ trợ tìm kiếm tức thời, lọc theo loại, mở lại chi tiết và xoá.
 */
public class LichSuTraCuu extends BaseActivity {

    private static final int COLOR_ACTIVE = Color.parseColor("#347454");
    private static final int COLOR_INACTIVE = Color.parseColor("#758078");

    private final List<HistoryEntry> allItems = new ArrayList<>();
    private String searchQuery = "";
    private String activeTypeFilter = null; // null = tất cả

    private LinearLayout listContainer;
    private TextView emptyView;
    private TextView countView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lich_su_tra_cuu);
    }

    @Override
    protected void setupUI() {
        listContainer = findViewById(R.id.history_list_container);
        emptyView = findViewById(R.id.history_empty);
        countView = findViewById(R.id.rhkyffcfcc1i);

        setupInputFields();
        setupAllButtons();
        updateFilterPills();
        reloadHistory();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listContainer != null) {
            reloadHistory();
        }
    }

    private void reloadHistory() {
        allItems.clear();
        allItems.addAll(HistoryStore.load(this));
        renderFiltered();
    }

    private void renderFiltered() {
        List<HistoryEntry> filtered = HistoryStore.filter(allItems, activeTypeFilter, searchQuery);
        countView.setText(filtered.size() + " lượt tra");
        listContainer.removeAllViews();

        if (filtered.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            emptyView.setText(allItems.isEmpty()
                    ? "Chưa có lịch sử tra cứu.\nHãy quét văn bản, nhận diện đồ vật hoặc chạm từ để bắt đầu."
                    : "Không tìm thấy kết quả phù hợp.");
            return;
        }

        emptyView.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < filtered.size(); i++) {
            HistoryEntry entry = filtered.get(i);
            if (i > 0) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
                divider.setBackgroundColor(Color.parseColor("#ECEFE9"));
                listContainer.addView(divider);
            }

            View row = inflater.inflate(R.layout.item_history_entry, listContainer, false);
            bindRow(row, entry);
            listContainer.addView(row);
        }
    }

    private void bindRow(View row, HistoryEntry entry) {
        TextView badge = row.findViewById(R.id.history_badge);
        TextView time = row.findViewById(R.id.history_time);
        TextView title = row.findViewById(R.id.history_title);
        TextView subtitle = row.findViewById(R.id.history_subtitle);
        View deleteBtn = row.findViewById(R.id.history_delete);

        badge.setText(badgeLabel(entry.type));
        time.setText(formatTime(entry.timestamp));
        title.setText(entry.title);
        if (entry.subtitle == null || entry.subtitle.isEmpty()) {
            subtitle.setVisibility(View.GONE);
        } else {
            subtitle.setVisibility(View.VISIBLE);
            subtitle.setText(entry.subtitle);
        }

        row.findViewById(R.id.history_row).setOnClickListener(v -> openEntry(entry));
        deleteBtn.setOnClickListener(v -> {
            HistoryStore.delete(this, entry.id);
            reloadHistory();
        });
    }

    private void openEntry(HistoryEntry entry) {
        if (HistoryEntry.TYPE_TEXT.equals(entry.type)) {
            Intent intent = new Intent(this, VanBanVaBanDich.class);
            intent.putExtra(VanBanVaBanDich.EXTRA_TYPED_TEXT, entry.sourceText);
            intent.putExtra(NhanDienVanBan.EXTRA_SOURCE, NhanDienVanBan.SOURCE_TYPED);
            startActivity(intent);
            return;
        }

        Intent intent = new Intent(this, ChiTietTuVung.class);
        intent.putExtra(ChiTietTuVung.EXTRA_WORD, entry.title);
        intent.putExtra(ChiTietTuVung.EXTRA_PHONETIC, entry.phonetic);
        intent.putExtra(ChiTietTuVung.EXTRA_MEANING_VI,
                entry.translatedText.isEmpty() ? entry.subtitle : entry.translatedText);
        intent.putExtra(ChiTietTuVung.EXTRA_DEFINITION_EN, entry.definitionEn);
        intent.putExtra(ChiTietTuVung.EXTRA_EXAMPLE_EN, entry.exampleEn);
        intent.putExtra(ChiTietTuVung.EXTRA_EXAMPLE_VI, entry.exampleVi);
        intent.putExtra(ChiTietTuVung.EXTRA_BADGE, badgeLabel(entry.type));
        intent.putExtra(ChiTietTuVung.EXTRA_SOURCE_LABEL,
                entry.sourceLabel.isEmpty() ? "Từ lịch sử tra cứu" : entry.sourceLabel);
        startActivity(intent);
    }

    private void setupInputFields() {
        InputManagerUtil.setupTextWatcher(this, R.id.rolybtsuw7mc, newValue -> {
            searchQuery = newValue == null ? "" : newValue;
            renderFiltered();
        });
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.ruj8pldij4r, () -> setTypeFilter(null));
        buttonConfigs.put(R.id.r30nfcukda9b, () -> setTypeFilter(HistoryEntry.TYPE_WORD));
        buttonConfigs.put(R.id.r9kidd72hru7, () -> setTypeFilter(HistoryEntry.TYPE_TEXT));
        buttonConfigs.put(R.id.r2gb86hiyda7, () -> setTypeFilter(HistoryEntry.TYPE_OBJECT));
        buttonConfigs.put(R.id.rje3z8powgb, this::showHistoryMenu);

        // Bottom navigation (Home / Library / Scan / History / Profile).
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

    private void setTypeFilter(String type) {
        activeTypeFilter = type;
        updateFilterPills();
        renderFiltered();
    }

    private void updateFilterPills() {
        stylePill(R.id.ruj8pldij4r, R.id.rhoa10eryzr, activeTypeFilter == null);
        stylePill(R.id.r30nfcukda9b, R.id.rqwrdu01arme, HistoryEntry.TYPE_WORD.equals(activeTypeFilter));
        stylePill(R.id.r9kidd72hru7, R.id.r4zentaco4zd, HistoryEntry.TYPE_TEXT.equals(activeTypeFilter));
        stylePill(R.id.r2gb86hiyda7, R.id.rb7c028e4y5, HistoryEntry.TYPE_OBJECT.equals(activeTypeFilter));
    }

    private void stylePill(int containerId, int textId, boolean active) {
        View container = findViewById(containerId);
        TextView text = findViewById(textId);
        if (container != null) {
            container.setBackgroundResource(active
                    ? R.drawable.cr100be8f0df : R.drawable.cr100bf0ebdd);
        }
        if (text != null) {
            text.setTextColor(active ? COLOR_ACTIVE : COLOR_INACTIVE);
        }
    }

    private void showHistoryMenu() {
        View anchor = findViewById(R.id.rje3z8powgb);
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Xóa toàn bộ lịch sử");
        menu.setOnMenuItemClickListener(item -> {
            if (allItems.isEmpty()) return true;
            AppDialog.show(this, "Xóa toàn bộ lịch sử?",
                    "Mọi mục tra cứu và quét gần đây sẽ bị xóa khỏi thiết bị. Các từ đã lưu trong bộ thẻ vẫn được giữ nguyên.",
                    "Xóa hết", () -> {
                        HistoryStore.clear(this);
                        reloadHistory();
                    }, "Hủy", true);
            return true;
        });
        menu.show();
    }

    private static String badgeLabel(String type) {
        if (HistoryEntry.TYPE_TEXT.equals(type)) return "Văn bản";
        if (HistoryEntry.TYPE_OBJECT.equals(type)) return "Đồ vật";
        return "Từ vựng";
    }

    private static String formatTime(long timestamp) {
        if (timestamp <= 0L) return "";
        return new SimpleDateFormat("dd/MM · HH:mm", Locale.getDefault()).format(new Date(timestamp));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
