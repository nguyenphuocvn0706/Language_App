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
            R.id.rt2migmiedv to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/kntgd6zh_expires_30_days.png",
            R.id.ri5hixk2jl3i to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/fplwfsal_expires_30_days.png",
            R.id.rd4sbei838pk to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/78gkwtqp_expires_30_days.png",
            R.id.r1v4xw62nlfx to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/jzgmkzef_expires_30_days.png",
            R.id.r9eh44y396su to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/dyvmpism_expires_30_days.png",
            R.id.rbnp6yj9stae to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/l1l5qfxo_expires_30_days.png",
            R.id.rrqffe5fcz6o to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/uhnr73df_expires_30_days.png",
            R.id.rsavx945y5y to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/3trvy6rx_expires_30_days.png"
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