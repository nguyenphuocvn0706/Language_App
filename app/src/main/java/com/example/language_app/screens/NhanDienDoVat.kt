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
            R.id.rvjyblyjjebj to R.drawable.figma_6z7hhe7s,
            R.id.rf4sbqyf1foe to R.drawable.figma_m827nlg3,
            R.id.r9izgpt2sdiu to R.drawable.figma_78hd2jkw,
            R.id.rw5luj1d7h8 to R.drawable.figma_f53eoxyl,
            R.id.r6a79xiqqdpo to R.drawable.figma_dmmnqg0r,
            R.id.r65qbp48xsxx to R.drawable.figma_xfhfceko,
            R.id.redzjrret6ms to R.drawable.figma_vh45dzuc,
            R.id.rlko4fi56b to R.drawable.figma_h6u07x5y,
            R.id.r11w021vttuk to R.drawable.figma_13i7e0ro,
            R.id.r8fu54ppwwmb to R.drawable.figma_6tdugsy0,
            R.id.ru0gm1p85db8 to R.drawable.figma_npw7n2zg,
            R.id.r9dx60vantn to R.drawable.figma_wwunh4sm,
            R.id.r03lpahckgzvb to R.drawable.figma_k353ifmi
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