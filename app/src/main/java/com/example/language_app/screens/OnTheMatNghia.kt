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
            R.id.rg3p3ao63bkt to R.drawable.figma_pu5zm7vl,
            R.id.r6p8w0xnxz36 to R.drawable.figma_0obdhwku,
            R.id.rlh8yr64sfeo to R.drawable.figma_bsbirqbo,
            R.id.rnid9aoq14p to R.drawable.figma_1ykuuolw,
            R.id.r3v0264o9y1l to R.drawable.figma_mftubqgt,
            R.id.rls202u873so to R.drawable.figma_ks5vqsly,
            R.id.rt5q5wrnald to R.drawable.figma_n82plnwh,
            R.id.rscej497tln to R.drawable.figma_rsl9gt2t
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