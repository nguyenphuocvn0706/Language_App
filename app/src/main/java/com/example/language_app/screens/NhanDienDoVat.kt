package com.example.language_app.screens

import com.example.language_app.R

import android.os.Bundle
import android.widget.ImageView
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Nhận Diện Đồ Vật (Object Recognition) Activity
 * Displays object recognition game/exercise with images and action buttons.
 *
 * Refactored to use utility classes for cleaner, maintainable code.
 */
class NhanDienDoVat : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_nhan_dien_do_vat)
    }

    override fun setupUI() {
        // Load all exercise images
        loadAllImages()
        
        // Setup action buttons
        setupAllButtons()
    }

    /**
     * Load all object images for recognition exercise.
     */
    private fun loadAllImages() {
        val imageConfigs = listOf(
            R.id.rvjyblyjjebj to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/6z7hhe7s_expires_30_days.png",
            R.id.rf4sbqyf1foe to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/m827nlg3_expires_30_days.png",
            R.id.r9izgpt2sdiu to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/78hd2jkw_expires_30_days.png",
            R.id.rw5luj1d7h8 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/f53eoxyl_expires_30_days.png",
            R.id.r6a79xiqqdpo to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/dmmnqg0r_expires_30_days.png",
            R.id.r65qbp48xsxx to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/xfhfceko_expires_30_days.png",
            R.id.redzjrret6ms to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/vh45dzuc_expires_30_days.png",
            R.id.rlko4fi56b to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/h6u07x5y_expires_30_days.png",
            R.id.r11w021vttuk to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/13i7e0ro_expires_30_days.png",
            R.id.r8fu54ppwwmb to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/6tdugsy0_expires_30_days.png",
            R.id.ru0gm1p85db8 to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/npw7n2zg_expires_30_days.png",
            R.id.r9dx60vantn to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/wwunh4sm_expires_30_days.png",
            R.id.r03lpahckgzvb to "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/k353ifmi_expires_30_days.png"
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
            R.id.rf4sbqyf1foe to { finish() },
            R.id.ri3y5oh9dua to { onButtonPressed("On-device toggle") },
            R.id.rrb0ua4awv3o to { onButtonPressed("Select plant") },
            R.id.rc5kea71o0vo to { onButtonPressed("Select cup") },
            R.id.roao4vklk2ib to { onButtonPressed("Select book") },
            R.id.rd6krxv48s to {
                logLifecycle("Saving recognised words")
                ScreenNavigator.open(this, NhanDienDoVatDaLuuThanhCong::class.java)
            },
            R.id.rdpmcra6mqbt to {
                logLifecycle("Opening text recognition")
                ScreenNavigator.open(this, NhanDienVanBan::class.java)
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