package com.example.language_app.screens

import com.example.language_app.R

import android.os.Bundle
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ButtonManagerUtil

/**
 * Chi Tiết Từ Vựng Đã Lưu Thành Công (Saved Vocabulary Details) Activity
 * Displays a confirmation popup over the vocabulary detail screen after a word
 * has been saved. Rendered as a translucent dialog activity so the underlying
 * screen stays visible behind the dimmed scrim, matching the Figma prototype.
 */
class ChiTietTuVungDaLuuThanhCong : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chi_tiet_tu_vung_da_luu_thanh_cong)
    }

    override fun setupUI() {
        setupButtons()
    }

    /**
     * Setup the back/dismiss button.
     */
    private fun setupButtons() {
        val buttonConfigs = mapOf(
            R.id.rq8b8ovjrzi to { onButtonPressed() }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    /**
     * Handle button press action.
     */
    private fun onButtonPressed() {
        logLifecycle("Acknowledgement pressed - returning to previous screen")
        finish()
    }
}
