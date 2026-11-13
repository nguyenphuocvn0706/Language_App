package com.example.language_app.screens;

import android.os.Bundle;
import android.widget.Toast;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.util.HashMap;
import java.util.Map;

/**
 * Văn Bản Và Bản Dịch (Text & Translation) Activity.
 *
 * <p>Màn kết quả OCR + bản dịch theo flow Figma:
 * <ul>
 *     <li>Mũi tên back quay lại màn trước.</li>
 *     <li>"Chụp lại ảnh" quay về màn Nhận diện văn bản.</li>
 *     <li>Chạm các từ gợi ý để mở Chi tiết từ vựng.</li>
 * </ul>
 */
public class VanBanVaBanDich extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_van_ban_va_ban_dich);
    }

    @Override
    protected void setupUI() {
        setupAllButtons();
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();

        // Figma: arrow-left -> back.
        buttonConfigs.put(R.id.r934xhbio7qt, () -> {
            logLifecycle("Closing text translation");
            finish();
        });

        // Figma: "Chụp lại ảnh" -> Nhận diện văn bản.
        buttonConfigs.put(R.id.rx01by3e3d7, () -> {
            logLifecycle("Returning to text scanner");
            ScreenNavigator.switchTab(this, NhanDienVanBan.class);
        });

        // Figma: Word initial -> Chi tiết từ vựng.
        buttonConfigs.put(R.id.rz397oudk83, () -> openVocabularyDetail("curiosity"));
        buttonConfigs.put(R.id.rdsavihv821m, () -> openVocabularyDetail("adventure"));
        buttonConfigs.put(R.id.rfhk0ik622vh, () -> openVocabularyDetail("notice"));

        // Figma chưa định nghĩa đích cho các điều khiển này.
        buttonConfigs.put(R.id.r7l0ym6m9s6y, () -> onButtonPressed("More options"));
        buttonConfigs.put(R.id.rd0qh0r94q1j, () -> onButtonPressed("Edit source text"));
        buttonConfigs.put(R.id.r6djr8dmoc2u, () -> onButtonPressed("Copy translation"));
        buttonConfigs.put(R.id.rlqtufh9uf6, () -> onButtonPressed("Listen to curiosity"));
        buttonConfigs.put(R.id.r2wa0pwtowlx, () -> onButtonPressed("Save adventure"));
        buttonConfigs.put(R.id.rhhh905pc6z, () -> onButtonPressed("Listen to notice"));
        buttonConfigs.put(R.id.rgg7tntxd1d9, () -> {
            Toast.makeText(this, "Đã lưu đoạn văn vào lịch sử", Toast.LENGTH_SHORT).show();
            onButtonPressed("Save text to history");
        });

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void openVocabularyDetail(String word) {
        logLifecycle("Opening vocabulary detail for " + word);
        ScreenNavigator.open(this, ChiTietTuVung.class);
    }

    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }
}
