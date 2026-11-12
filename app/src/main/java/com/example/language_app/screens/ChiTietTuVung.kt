package com.example.language_app.screens

import com.example.language_app.R

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Chi Tiết Từ Vựng (Vocabulary Details) Activity
 * Displays vocabulary term with associated images and action buttons.
 *
 * Refactored to use utility classes for cleaner, maintainable code.
 */
class ChiTietTuVung : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chi_tiet_tu_vung)
    }

    override fun setupUI() {
        // Load all images using centralized utility
        loadAllImages()
        
        // Setup all button click listeners
        setupAllButtons()
    }

    /**
     * Load all images from their URLs.
     * Centralized image loading eliminates duplicate Glide calls.
     */
    private fun loadAllImages() {
        val imageConfigs = listOf(
            R.id.rt2migmiedv to R.drawable.figma_kntgd6zh,
            R.id.ri5hixk2jl3i to R.drawable.figma_fplwfsal,
            R.id.rd4sbei838pk to R.drawable.figma_78gkwtqp,
            R.id.r1v4xw62nlfx to R.drawable.figma_jzgmkzef,
            R.id.r9eh44y396su to R.drawable.figma_dyvmpism,
            R.id.rbnp6yj9stae to R.drawable.figma_l1l5qfxo,
            R.id.rrqffe5fcz6o to R.drawable.figma_uhnr73df,
            R.id.rsavx945y5y to R.drawable.figma_3trvy6rx
        )

        for ((imageViewId, imageUrl) in imageConfigs) {
            val imageView = findViewById<ImageView>(imageViewId)
            ImageLoaderUtil.loadImage(this, imageUrl, imageView)
        }
    }

    /**
     * Setup all button click listeners.
     * Centralizes button listener logic for easier maintenance.
     */
    private fun setupAllButtons() {
        val buttonConfigs = mapOf(
            R.id.ri5hixk2jl3i to { finish() },
            R.id.ra7sckgrble to { onButtonPressed("Button 1") },
            R.id.rl3yc6ysrfa to { onButtonPressed("Button 2") },
            R.id.rlo4dj5ke9b to {
                logLifecycle("Saving vocabulary word")
                ScreenNavigator.open(this, ChiTietTuVungDaLuuThanhCong::class.java)
            }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    /**
     * Handle button press action.
     * @param buttonName Display name of the pressed button
     */
    private fun onButtonPressed(buttonName: String) {
        println("Pressed")
        logLifecycle("$buttonName pressed")
    }
}