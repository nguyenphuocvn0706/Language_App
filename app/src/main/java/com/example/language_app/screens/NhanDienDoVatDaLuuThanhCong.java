package com.example.language_app.screens;

import android.os.Bundle;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * Nhận Diện Đồ Vật Đã Lưu Thành Công (Object Recognition Saved) Activity
 * Displays a confirmation popup over the object recognition screen after words
 * have been saved. Rendered as a translucent dialog activity so the underlying
 * screen stays visible behind the dimmed scrim, matching the Figma prototype.
 */
public class NhanDienDoVatDaLuuThanhCong extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nhan_dien_do_vat_da_luu_thanh_cong);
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
        buttonConfigs.put(R.id.rclo4v8yzfnv, this::onButtonPressed);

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
