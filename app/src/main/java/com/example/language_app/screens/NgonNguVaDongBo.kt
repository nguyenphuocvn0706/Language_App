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
            R.id.r6ogup1mw80x to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/fss83phw_expires_30_days.png",
            R.id.rwj071vqjbw to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/sm7l7q4g_expires_30_days.png",
            R.id.rjdd3bimdgj to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/qr5281p1_expires_30_days.png",
            R.id.rxtbkkzk6y2 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/nv6o1nkt_expires_30_days.png",
            R.id.rxmbnb4b3fm8 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/c0k4o6n8_expires_30_days.png",
            R.id.rf723yf976zp to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/zyptfmde_expires_30_days.png",
            R.id.rsc39119dmy to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/w00ni51n_expires_30_days.png",
            R.id.rczu2tlr3z08 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/2d1tkwgo_expires_30_days.png",
            R.id.r3jkrptm2ed4 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/xi3p9gis_expires_30_days.png",
            R.id.riq86qn09ic to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/ddiinvdl_expires_30_days.png",
            R.id.rk7pd0524amh to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/7iollvib_expires_30_days.png",
            R.id.r7gig3zxqcoc to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/eul3rbld_expires_30_days.png"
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