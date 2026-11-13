package com.example.language_app.screens;

import android.os.Bundle;
import android.widget.ImageView;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.util.HashMap;
import java.util.Map;

/**
 * Nhận Diện Đồ Vật (Object Recognition) Activity
 * Displays object recognition game/exercise with images and action buttons.
 */
public class NhanDienDoVat extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nhan_dien_do_vat);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        setupAllButtons();
    }

    /**
     * Load all object images for recognition exercise.
     */
    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.rvjyblyjjebj,
                R.id.rf4sbqyf1foe,
                R.id.r9izgpt2sdiu,
                R.id.rw5luj1d7h8,
                R.id.r6a79xiqqdpo,
                R.id.r65qbp48xsxx,
                R.id.redzjrret6ms,
                R.id.rlko4fi56b,
                R.id.r11w021vttuk,
                R.id.r8fu54ppwwmb,
                R.id.ru0gm1p85db8,
                R.id.r9dx60vantn,
                R.id.r03lpahckgzvb
        };
        int[] drawables = {
                R.drawable.figma_6z7hhe7s,
                R.drawable.figma_m827nlg3,
                R.drawable.figma_78hd2jkw,
                R.drawable.figma_f53eoxyl,
                R.drawable.figma_dmmnqg0r,
                R.drawable.figma_xfhfceko,
                R.drawable.figma_vh45dzuc,
                R.drawable.figma_h6u07x5y,
                R.drawable.figma_13i7e0ro,
                R.drawable.figma_6tdugsy0,
                R.drawable.figma_npw7n2zg,
                R.drawable.figma_wwunh4sm,
                R.drawable.figma_k353ifmi
        };

        for (int i = 0; i < imageViewIds.length; i++) {
            ImageView imageView = findViewById(imageViewIds[i]);
            ImageLoaderUtil.loadImage(this, drawables[i], imageView);
        }
    }

    /**
     * Setup all action buttons.
     */
    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.rf4sbqyf1foe, this::finish);
        buttonConfigs.put(R.id.ri3y5oh9dua, () -> onButtonPressed("On-device toggle"));
        buttonConfigs.put(R.id.rrb0ua4awv3o, () -> onButtonPressed("Select plant"));
        buttonConfigs.put(R.id.rc5kea71o0vo, () -> onButtonPressed("Select cup"));
        buttonConfigs.put(R.id.roao4vklk2ib, () -> onButtonPressed("Select book"));
        buttonConfigs.put(R.id.rd6krxv48s, () -> {
            logLifecycle("Saving recognised words");
            ScreenNavigator.open(this, NhanDienDoVatDaLuuThanhCong.class);
        });
        buttonConfigs.put(R.id.rdpmcra6mqbt, () -> {
            logLifecycle("Opening text recognition");
            ScreenNavigator.open(this, NhanDienVanBan.class);
        });

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    /**
     * Handle button press action.
     *
     * @param buttonName Display name of the pressed button
     */
    private void onButtonPressed(String buttonName) {
        System.out.println("Pressed");
        logLifecycle(buttonName + " pressed");
    }
}
