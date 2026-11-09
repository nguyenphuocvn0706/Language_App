package com.example.language_app.screens

import com.example.language_app.R
import com.example.language_app.HomeActivity
import com.example.language_app.ProfileActivity

import android.os.Bundle
import android.widget.ImageView
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Nhận Diện Văn Bản (Text Recognition) Activity.
 *
 * Màn quét văn bản theo flow Figma:
 * - Tag "Đồ vật" mở màn Nhận diện đồ vật.
 * - Nút chụp (shutter) mở màn Văn bản và bản dịch.
 * - Bottom navigation giữ nguyên hành vi của các tab còn lại.
 */
class NhanDienVanBan : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_nhan_dien_van_ban)
    }

    override fun setupUI() {
        loadAllImages()
        setupAllButtons()
    }

    private fun loadAllImages() {
        // Ảnh chụp văn bản là ảnh thật, tải từ URL.
        // Toàn bộ icon còn lại dùng drawable cục bộ để luôn hiển thị đúng như Figma.
        val cameraScene = findViewById<ImageView>(R.id.r8c6v9tqkki7)
        ImageLoaderUtil.loadImage(
            this,
            "https://storage.googleapis.com/tagjs-prod.appspot.com/v1/WxkFv6e3MU/rrzea7zk_expires_30_days.png",
            cameraScene
        )
    }

    private fun setupAllButtons() {
        val buttonConfigs = mapOf(
            // Tab "Văn bản" đang active.
            R.id.r2ocp1ydpjfq to { onButtonPressed("Text tab") },

            // Figma: Tag "Đồ vật" -> Nhận diện đồ vật.
            R.id.r8zn9a6mdetq to {
                logLifecycle("Switching to object recognition")
                ScreenNavigator.open(this, NhanDienDoVat::class.java)
            },

            // Figma: Capture shutter -> Văn bản và bản dịch.
            R.id.rlt13qlg8ijj to {
                logLifecycle("Recognising captured text")
                ScreenNavigator.open(this, VanBanVaBanDich::class.java)
            },

            // Các điều khiển chưa có đích trong Figma.
            R.id.rks5zgjpq30j to { onButtonPressed("Gallery import") },
            R.id.rd3y1m9ba0j to { onButtonPressed("Text input") },
            R.id.reiprl6ys58i to { onButtonPressed("Help") },
            R.id.rbwke3xdlq7w to { onButtonPressed("Alignment tip") },

            // Bottom navigation.
            R.id.rrav5yiyw8k to { ScreenNavigator.switchTab(this, HomeActivity::class.java) },
            R.id.r8hbxdwoxrdk to { ScreenNavigator.switchTab(this, ThuVienBoThe::class.java) },
            R.id.r90livg8tdo6 to { onButtonPressed("Scan tab (current)") },
            R.id.r9mrr86ouds to { ScreenNavigator.switchTab(this, LichSuTraCuu::class.java) },
            R.id.r7k3z8jzunxg to { ScreenNavigator.switchTab(this, ProfileActivity::class.java) }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    private fun onButtonPressed(buttonName: String) {
        logLifecycle("$buttonName pressed")
    }
}
