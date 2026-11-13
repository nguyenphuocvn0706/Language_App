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
 * Chi Tiết Từ Vựng (Vocabulary Details) Activity
 * Displays vocabulary term with associated images and action buttons.
 */
public class ChiTietTuVung extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_tu_vung);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        setupAllButtons();
    }

    /**
     * Load all images using the centralized utility.
     */
    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.rt2migmiedv,
                R.id.ri5hixk2jl3i,
                R.id.rd4sbei838pk,
                R.id.r1v4xw62nlfx,
                R.id.r9eh44y396su,
                R.id.rbnp6yj9stae,
                R.id.rrqffe5fcz6o,
                R.id.rsavx945y5y
        };
        int[] drawables = {
                R.drawable.figma_kntgd6zh,
                R.drawable.figma_fplwfsal,
                R.drawable.figma_78gkwtqp,
                R.drawable.figma_jzgmkzef,
                R.drawable.figma_dyvmpism,
                R.drawable.figma_l1l5qfxo,
                R.drawable.figma_uhnr73df,
                R.drawable.figma_3trvy6rx
        };

        for (int i = 0; i < imageViewIds.length; i++) {
            ImageView imageView = findViewById(imageViewIds[i]);
            ImageLoaderUtil.loadImage(this, drawables[i], imageView);
        }
    }

    /**
     * Setup all button click listeners.
     */
    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.ri5hixk2jl3i, this::finish);
        buttonConfigs.put(R.id.ra7sckgrble, () -> onButtonPressed("Button 1"));
        buttonConfigs.put(R.id.rl3yc6ysrfa, () -> onButtonPressed("Button 2"));
        buttonConfigs.put(R.id.rlo4dj5ke9b, () -> {
            logLifecycle("Saving vocabulary word");
            ScreenNavigator.open(this, ChiTietTuVungDaLuuThanhCong.class);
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
