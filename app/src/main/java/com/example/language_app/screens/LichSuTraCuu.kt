package com.example.language_app.screens

import com.example.language_app.R
import com.example.language_app.HomeActivity
import com.example.language_app.ProfileActivity

import android.os.Bundle
import android.widget.ImageView
import android.widget.EditText
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.InputManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Lịch Sử Tra Cứu (Search History) Activity
 * Displays search history with ability to perform new searches.
 * Includes search input field and filter/action buttons.
 *
 * Refactored to use utility classes for cleaner, maintainable code.
 */
class LichSuTraCuu : BaseActivity() {
    private var editTextValue1: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lich_su_tra_cuu)
    }

    override fun setupUI() {
        // Load all images
        loadAllImages()
        
        // Setup input fields with TextWatchers
        setupInputFields()
        
        // Setup action buttons
        setupAllButtons()
    }

    /**
     * Load all history and UI images.
     */
    private fun loadAllImages() {
        val imageConfigs = listOf(
            R.id.r2pmsed8nnpb to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/pacd6qx8_expires_30_days.png",
            R.id.rje3z8powgb to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/cxv2ejsy_expires_30_days.png",
            R.id.ra91c2ur1nrg to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/w14gufx6_expires_30_days.png",
            R.id.r0qe5npsgj50g to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/qlkd11th_expires_30_days.png",
            R.id.r291fqgx0afr to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/w53t2jes_expires_30_days.png",
            R.id.rygahzui9lo to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/m9eu7m7y_expires_30_days.png",
            R.id.roszpuin5q to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/gr3ely1r_expires_30_days.png",
            R.id.rxweuaukid9m to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/7rn7ckp6_expires_30_days.png",
            R.id.rtdprukiogt to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/9qmtxkcb_expires_30_days.png",
            R.id.ren69arw4374 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/vym52mmn_expires_30_days.png",
            R.id.rs2wlrizcwam to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/8f3un6vr_expires_30_days.png"
        )

        for ((imageViewId, imageUrl) in imageConfigs) {
            val imageView = findViewById<ImageView>(imageViewId)
            ImageLoaderUtil.loadImage(this, imageUrl, imageView)
        }
    }

    /**
     * Setup input field TextWatchers for state tracking.
     */
    private fun setupInputFields() {
        InputManagerUtil.setupTextWatcher(this, R.id.rolybtsuw7mc) { newValue ->
            editTextValue1 = newValue
            logLifecycle("Search input changed: $newValue")
        }
    }

    /**
     * Setup all action buttons.
     */
    private fun setupAllButtons() {
        val buttonConfigs = mapOf(
            R.id.ruj8pldij4r to { onButtonPressed("Filter: all") },
            R.id.r30nfcukda9b to { onButtonPressed("Filter: vocabulary") },
            R.id.r9kidd72hru7 to { onButtonPressed("Filter: text") },
            R.id.r2gb86hiyda7 to { onButtonPressed("Filter: objects") },
            R.id.rlslwmg4mfp9 to { openVocabularyDetail() },
            R.id.rqy4n0ykluk to { openVocabularyDetail() },
            R.id.r0o3tf75k9va to { openVocabularyDetail() },
            R.id.rnj41wsh5wmo to { openVocabularyDetail() },

            // Bottom navigation (Figma: Home / Library / Scan / History / Profile).
            R.id.r43t8j2rkcm3 to { ScreenNavigator.switchTab(this, HomeActivity::class.java) },
            R.id.rt6ip7tocyv to { ScreenNavigator.switchTab(this, ThuVienBoThe::class.java) },
            R.id.rdnuknwrpe0j to { ScreenNavigator.switchTab(this, NhanDienVanBan::class.java) },
            R.id.rblda5jyx9l9 to { ScreenNavigator.switchTab(this, ProfileActivity::class.java) }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    /**
     * Handle button press action.
     * @param buttonName Display name of the pressed button
     */
    private fun openVocabularyDetail() {
        logLifecycle("Opening vocabulary detail")
        ScreenNavigator.open(this, ChiTietTuVung::class.java)
    }

    private fun onButtonPressed(buttonName: String) {
        logLifecycle("$buttonName pressed - Search value: $editTextValue1")
    }
}