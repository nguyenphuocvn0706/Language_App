package com.example.language_app.screens;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nhận Diện Đồ Vật Đã Lưu Thành Công (Object Recognition Saved) Activity
 * Displays a confirmation popup over the object recognition screen after words
 * have been saved. Rendered as a translucent dialog activity so the underlying
 * screen stays visible behind the dimmed scrim, matching the Figma prototype.
 */
public class NhanDienDoVatDaLuuThanhCong extends BaseActivity {

    public static final String EXTRA_SAVED_WORDS = "com.example.language_app.extra.SAVED_WORDS";
    public static final String EXTRA_DECK_NAME = "com.example.language_app.extra.DECK_NAME";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nhan_dien_do_vat_da_luu_thanh_cong);
    }

    @Override
    protected void setupUI() {
        bindSummary();
        setupButtons();
    }

    private void bindSummary() {
        Intent intent = getIntent();
        ArrayList<String> words = intent == null
                ? null : intent.getStringArrayListExtra(EXTRA_SAVED_WORDS);
        String deckName = intent == null ? null : intent.getStringExtra(EXTRA_DECK_NAME);
        if (deckName == null || deckName.trim().isEmpty()) {
            deckName = "Everyday English";
        }

        TextView summaryView = findViewById(R.id.rfyhlbfvsjx);
        if (summaryView == null || words == null || words.isEmpty()) return;

        summaryView.setText(formatSummary(words, deckName));
    }

    static String formatSummary(List<String> words, String deckName) {
        StringBuilder joined = new StringBuilder();
        int displayCount = Math.min(words.size(), 6);
        for (int i = 0; i < displayCount; i++) {
            if (i > 0) joined.append(", ");
            joined.append(words.get(i));
        }
        if (words.size() > displayCount) {
            joined.append("…");
        }
        return "Đã thêm " + words.size() + " từ: " + joined + "\nvào bộ thẻ " + deckName + ".";
    }

    private void setupButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.rclo4v8yzfnv, this::onButtonPressed);

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void onButtonPressed() {
        logLifecycle("Acknowledgement pressed - returning to previous screen");
        finish();
    }
}
