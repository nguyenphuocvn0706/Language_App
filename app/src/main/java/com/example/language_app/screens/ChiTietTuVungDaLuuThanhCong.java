package com.example.language_app.screens;

import android.os.Bundle;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * Chi Tiết Từ Vựng Đã Lưu Thành Công (Saved Vocabulary Details) Activity
 * Displays a confirmation popup over the vocabulary detail screen after a word
 * has been saved. Rendered as a translucent dialog activity so the underlying
 * screen stays visible behind the dimmed scrim, matching the Figma prototype.
 */
public class ChiTietTuVungDaLuuThanhCong extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_tu_vung_da_luu_thanh_cong);
    }

    @Override
    protected void setupUI() {
        setupButtons();
    }

    /**
     * Setup the back/dismiss button.
     */
    private void setupButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.rq8b8ovjrzi, this::onButtonPressed);

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    /**
     * Handle button press action.
     */
    private void onButtonPressed() {
        logLifecycle("Acknowledgement pressed - returning to previous screen");
        finish();
    }
}
