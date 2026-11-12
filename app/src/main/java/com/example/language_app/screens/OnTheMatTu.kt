package com.example.language_app.screens

import com.example.language_app.R

import android.os.Bundle
import android.widget.ImageView
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Ôn Thể Mát Từ (Word Flashcard) Activity
 * Displays flashcard-based learning exercise focused on word vocabulary.
 *
 * Refactored to use utility classes for cleaner, maintainable code.
 */
class OnTheMatTu : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_on_the_mat_tu)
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
            R.id.r65k4koeayab to R.drawable.figma_vw11pb6j,
            R.id.rled6vjydzw8 to R.drawable.figma_zxc4rrmg,
            R.id.r5uzbubwet4p to R.drawable.figma_8lrqwwl0,
            R.id.rofhchvrk8e9 to R.drawable.figma_65eyy3jr,
            R.id.r15jqpds5guu to R.drawable.figma_eihmdgd3,
            R.id.rwcxb0ybph7m to R.drawable.figma_vrcv8d0d,
            R.id.rgxkf8jkpj4n to R.drawable.figma_bpj7pz1k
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
            R.id.rled6vjydzw8 to { finish() },
            R.id.rzaypz371qv to { onButtonPressed("Card category") },
            R.id.ruljyxhlpoi to {
                logLifecycle("Flipping card to meaning side")
                ScreenNavigator.open(this, OnTheMatNghia::class.java)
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