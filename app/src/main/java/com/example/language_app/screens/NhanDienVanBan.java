package com.example.language_app.screens;

import android.os.Bundle;
import android.widget.ImageView;

import com.example.language_app.HomeActivity;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.util.HashMap;
import java.util.Map;

/**
 * Nhận Diện Văn Bản (Text Recognition) Activity.
 *
 * <p>Màn quét văn bản theo flow Figma:
 * <ul>
 *     <li>Tag "Đồ vật" mở màn Nhận diện đồ vật.</li>
 *     <li>Nút chụp (shutter) mở màn Văn bản và bản dịch.</li>
 *     <li>Bottom navigation giữ nguyên hành vi của các tab còn lại.</li>
 * </ul>
 */
public class NhanDienVanBan extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nhan_dien_van_ban);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        setupAllButtons();
    }

    private void loadAllImages() {
        // Ảnh chụp văn bản là ảnh thật, tải từ URL.
        // Toàn bộ icon còn lại dùng drawable cục bộ để luôn hiển thị đúng như Figma.
        ImageView cameraScene = findViewById(R.id.r8c6v9tqkki7);
        ImageLoaderUtil.loadImage(this, R.drawable.figma_rrzea7zk, cameraScene);
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();

        // Tab "Văn bản" đang active.
        buttonConfigs.put(R.id.r2ocp1ydpjfq, () -> onButtonPressed("Text tab"));

        // Figma: Tag "Đồ vật" -> Nhận diện đồ vật.
        buttonConfigs.put(R.id.r8zn9a6mdetq, () -> {
            logLifecycle("Switching to object recognition");
            ScreenNavigator.open(this, NhanDienDoVat.class);
        });

        // Figma: Capture shutter -> Văn bản và bản dịch.
        buttonConfigs.put(R.id.rlt13qlg8ijj, () -> {
            logLifecycle("Recognising captured text");
            ScreenNavigator.open(this, VanBanVaBanDich.class);
        });

        // Các điều khiển chưa có đích trong Figma.
        buttonConfigs.put(R.id.rks5zgjpq30j, () -> onButtonPressed("Gallery import"));
        buttonConfigs.put(R.id.rd3y1m9ba0j, () -> onButtonPressed("Text input"));
        buttonConfigs.put(R.id.reiprl6ys58i, () -> onButtonPressed("Help"));
        buttonConfigs.put(R.id.rbwke3xdlq7w, () -> onButtonPressed("Alignment tip"));

        // Bottom navigation.
        buttonConfigs.put(R.id.rrav5yiyw8k,
                () -> ScreenNavigator.switchTab(this, HomeActivity.class));
        buttonConfigs.put(R.id.r8hbxdwoxrdk,
                () -> ScreenNavigator.switchTab(this, ThuVienBoThe.class));
        buttonConfigs.put(R.id.r90livg8tdo6, () -> onButtonPressed("Scan tab (current)"));
        buttonConfigs.put(R.id.r9mrr86ouds,
                () -> ScreenNavigator.switchTab(this, LichSuTraCuu.class));
        buttonConfigs.put(R.id.r7k3z8jzunxg,
                () -> ScreenNavigator.switchTab(this, ProfileActivity.class));

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }
}
