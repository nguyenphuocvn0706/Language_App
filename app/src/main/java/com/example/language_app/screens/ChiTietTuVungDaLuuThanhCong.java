package com.example.language_app.screens;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * Chi Tiết Từ Vựng Đã Lưu Thành Công (Saved Vocabulary Details) Activity.
 */
public class ChiTietTuVungDaLuuThanhCong extends BaseActivity {

    public static final String EXTRA_WORD = "com.example.language_app.extra.SAVED_WORD";
    public static final String EXTRA_DECK_NAME = "com.example.language_app.extra.SAVED_DECK_NAME";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_tu_vung_da_luu_thanh_cong);
    }

    @Override
    protected void setupUI() {
        Intent intent = getIntent();
        String word = intent == null ? null : intent.getStringExtra(EXTRA_WORD);
        String deckName = intent == null ? null : intent.getStringExtra(EXTRA_DECK_NAME);
        TextView summary = findViewById(R.id.r8r69e7o4wr7);
        if (summary != null && word != null && !word.trim().isEmpty()) {
            String deck = (deckName == null || deckName.trim().isEmpty())
                    ? "Everyday English" : deckName.trim();
            summary.setText("Đã thêm “" + word.trim() + "” vào bộ thẻ\n" + deck + ".");
        }

        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.rq8b8ovjrzi, this::finish);
        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }
}
