package com.example.language_app.screens

import com.example.language_app.R
import com.example.language_app.LoginActivity

import android.os.Bundle
import android.widget.ImageView
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Ngôn Ngữ Và Đồng Bộ (Language & Sync Settings) Activity
 * Allows users to configure language preferences and synchronization settings.
 *
 * Refactored to use utility classes for cleaner, maintainable code.
 */
class NgonNguVaDongBo : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ngon_ngu_va_dong_bo)
    }

    override fun setupUI() {
        // Load all setting images
        loadAllImages()
        
        // Setup action buttons
        setupAllButtons()
    }

    /**
     * Load all settings and UI images.
     */
    private fun loadAllImages() {
        val imageConfigs = listOf(
            R.id.r6ogup1mw80x to R.drawable.figma_fss83phw,
            R.id.rwj071vqjbw to R.drawable.figma_sm7l7q4g,
            R.id.rjdd3bimdgj to R.drawable.figma_qr5281p1,
            R.id.rxtbkkzk6y2 to R.drawable.figma_nv6o1nkt,
            R.id.rxmbnb4b3fm8 to R.drawable.figma_c0k4o6n8,
            R.id.rf723yf976zp to R.drawable.figma_zyptfmde,
            R.id.rsc39119dmy to R.drawable.figma_w00ni51n,
            R.id.rczu2tlr3z08 to R.drawable.figma_2d1tkwgo,
            R.id.r3jkrptm2ed4 to R.drawable.figma_xi3p9gis,
            R.id.riq86qn09ic to R.drawable.figma_ddiinvdl,
            R.id.rk7pd0524amh to R.drawable.figma_7iollvib,
            R.id.r7gig3zxqcoc to R.drawable.figma_eul3rbld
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
            R.id.rwj071vqjbw to { finish() },
            R.id.ry7cpw5qynl to { onButtonPressed("Language pack") },
            R.id.riwz1ita11rh to {
                logLifecycle("Opening login for account sync")
                ScreenNavigator.open(this, LoginActivity::class.java)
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