package com.example.language_app.screens

import com.example.language_app.R

import android.os.Bundle
import android.widget.ImageView
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil

/**
 * Ôn Thể Mát Nghĩa (Meaning Flashcard) Activity
 * Displays flashcard-based learning exercise focused on word meanings.
 *
 * Refactored to use utility classes for cleaner, maintainable code.
 */
class OnTheMatNghia : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_on_the_mat_nghia)
    }

    override fun setupUI() {
        // Load all flashcard images
        loadAllImages()
        
        // Setup action buttons
        setupAllButtons()
    }

    /**
     * Load all flashcard images.
     */
    private fun loadAllImages() {
        val imageConfigs = listOf(
            R.id.rg3p3ao63bkt to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/pu5zm7vl_expires_30_days.png",
            R.id.r6p8w0xnxz36 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/0obdhwku_expires_30_days.png",
            R.id.rlh8yr64sfeo to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/bsbirqbo_expires_30_days.png",
            R.id.rnid9aoq14p to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/1ykuuolw_expires_30_days.png",
            R.id.r3v0264o9y1l to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/mftubqgt_expires_30_days.png",
            R.id.rls202u873so to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/ks5vqsly_expires_30_days.png",
            R.id.rt5q5wrnald to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/n82plnwh_expires_30_days.png",
            R.id.rscej497tln to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/rsl9gt2t_expires_30_days.png"
        )

        for ((imageViewId, imageUrl) in imageConfigs) {
            val imageView = findViewById<ImageView>(imageViewId)
            ImageLoaderUtil.loadImage(this, imageUrl, imageView)
        }
    }

    /**
     * Setup all action buttons.
     */
    private fun setupAllButtons() {
        val buttonConfigs = mapOf(
            R.id.r6p8w0xnxz36 to { finish() },
            R.id.rnryavf1owq8 to { onButtonPressed() }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    /**
     * Handle button press action.
     */
    private fun onButtonPressed() {
        println("Pressed")
        logLifecycle("Button pressed")
    }
}