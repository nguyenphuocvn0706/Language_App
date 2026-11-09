package com.example.language_app.screens

import com.example.language_app.R

import android.os.Bundle
import android.widget.Toast
import com.example.language_app.utils.BaseActivity
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.ScreenNavigator

/**
 * Văn Bản Và Bản Dịch (Text & Translation) Activity.
 *
 * Màn kết quả OCR + bản dịch theo flow Figma:
 * - Mũi tên back quay lại màn trước.
 * - "Chụp lại ảnh" quay về màn Nhận diện văn bản.
 * - Chạm các từ gợi ý để mở Chi tiết từ vựng.
 */
class VanBanVaBanDich : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_van_ban_va_ban_dich)
    }

    override fun setupUI() {
        setupAllButtons()
    }

    private fun setupAllButtons() {
        val buttonConfigs = mapOf(
            // Figma: arrow-left -> back.
            R.id.r934xhbio7qt to {
                logLifecycle("Closing text translation")
                finish()
            },

            // Figma: "Chụp lại ảnh" -> Nhận diện văn bản.
            R.id.rx01by3e3d7 to {
                logLifecycle("Returning to text scanner")
                ScreenNavigator.switchTab(this, NhanDienVanBan::class.java)
            },

            // Figma: Word initial -> Chi tiết từ vựng.
            R.id.rz397oudk83 to { openVocabularyDetail("curiosity") },
            R.id.rdsavihv821m to { openVocabularyDetail("adventure") },
            R.id.rfhk0ik622vh to { openVocabularyDetail("notice") },

            // Figma chưa định nghĩa đích cho các điều khiển này.
            R.id.r7l0ym6m9s6y to { onButtonPressed("More options") },
            R.id.rd0qh0r94q1j to { onButtonPressed("Edit source text") },
            R.id.r6djr8dmoc2u to { onButtonPressed("Copy translation") },
            R.id.rlqtufh9uf6 to { onButtonPressed("Listen to curiosity") },
            R.id.r2wa0pwtowlx to { onButtonPressed("Save adventure") },
            R.id.rhhh905pc6z to { onButtonPressed("Listen to notice") },
            R.id.rgg7tntxd1d9 to {
                Toast.makeText(this, "Đã lưu đoạn văn vào lịch sử", Toast.LENGTH_SHORT).show()
                onButtonPressed("Save text to history")
            }
        )

        ButtonManagerUtil.setupButtons(this, buttonConfigs)
    }

    private fun openVocabularyDetail(word: String) {
        logLifecycle("Opening vocabulary detail for $word")
        ScreenNavigator.open(this, ChiTietTuVung::class.java)
    }

    private fun onButtonPressed(buttonName: String) {
        logLifecycle("$buttonName pressed")
    }
}
