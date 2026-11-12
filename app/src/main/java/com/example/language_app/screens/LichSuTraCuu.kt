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
            R.id.r2pmsed8nnpb to R.drawable.figma_pacd6qx8,
            R.id.rje3z8powgb to R.drawable.figma_cxv2ejsy,
            R.id.ra91c2ur1nrg to R.drawable.figma_w14gufx6,
            R.id.r0qe5npsgj50g to R.drawable.figma_qlkd11th,
            R.id.r291fqgx0afr to R.drawable.figma_w53t2jes,
            R.id.rygahzui9lo to R.drawable.figma_m9eu7m7y,
            R.id.roszpuin5q to R.drawable.figma_gr3ely1r,
            R.id.rxweuaukid9m to R.drawable.figma_7rn7ckp6,
            R.id.rtdprukiogt to R.drawable.figma_9qmtxkcb,
            R.id.ren69arw4374 to R.drawable.figma_vym52mmn,
            R.id.rs2wlrizcwam to R.drawable.figma_8f3un6vr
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