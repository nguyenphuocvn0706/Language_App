package com.example.language_app.screens;

import android.os.Bundle;
import android.widget.ImageView;

import com.example.language_app.HomeActivity;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;
import com.example.language_app.utils.InputManagerUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.util.HashMap;
import java.util.Map;

/**
 * Lịch Sử Tra Cứu (Search History) Activity
 * Displays search history with ability to perform new searches.
 * Includes search input field and filter/action buttons.
 */
public class LichSuTraCuu extends BaseActivity {
    private String editTextValue1 = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lich_su_tra_cuu);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        setupInputFields();
        setupAllButtons();
    }

    /**
     * Load all history and UI images.
     */
    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.r2pmsed8nnpb,
                R.id.rje3z8powgb,
                R.id.ra91c2ur1nrg,
                R.id.r0qe5npsgj50g,
                R.id.r291fqgx0afr,
                R.id.rygahzui9lo,
                R.id.roszpuin5q,
                R.id.rxweuaukid9m,
                R.id.rtdprukiogt,
                R.id.ren69arw4374,
                R.id.rs2wlrizcwam
        };
        int[] drawables = {
                R.drawable.figma_pacd6qx8,
                R.drawable.figma_cxv2ejsy,
                R.drawable.figma_w14gufx6,
                R.drawable.figma_qlkd11th,
                R.drawable.figma_w53t2jes,
                R.drawable.figma_m9eu7m7y,
                R.drawable.figma_gr3ely1r,
                R.drawable.figma_7rn7ckp6,
                R.drawable.figma_9qmtxkcb,
                R.drawable.figma_vym52mmn,
                R.drawable.figma_8f3un6vr
        };

        for (int i = 0; i < imageViewIds.length; i++) {
            ImageView imageView = findViewById(imageViewIds[i]);
            ImageLoaderUtil.loadImage(this, drawables[i], imageView);
        }
    }

    /**
     * Setup input field TextWatchers for state tracking.
     */
    private void setupInputFields() {
        InputManagerUtil.setupTextWatcher(this, R.id.rolybtsuw7mc, newValue -> {
            editTextValue1 = newValue;
            logLifecycle("Search input changed: " + newValue);
        });
    }

    /**
     * Setup all action buttons.
     */
    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.ruj8pldij4r, () -> onButtonPressed("Filter: all"));
        buttonConfigs.put(R.id.r30nfcukda9b, () -> onButtonPressed("Filter: vocabulary"));
        buttonConfigs.put(R.id.r9kidd72hru7, () -> onButtonPressed("Filter: text"));
        buttonConfigs.put(R.id.r2gb86hiyda7, () -> onButtonPressed("Filter: objects"));
        buttonConfigs.put(R.id.rlslwmg4mfp9, this::openVocabularyDetail);
        buttonConfigs.put(R.id.rqy4n0ykluk, this::openVocabularyDetail);
        buttonConfigs.put(R.id.r0o3tf75k9va, this::openVocabularyDetail);
        buttonConfigs.put(R.id.rnj41wsh5wmo, this::openVocabularyDetail);

        // Bottom navigation (Figma: Home / Library / Scan / History / Profile).
        buttonConfigs.put(R.id.r43t8j2rkcm3,
                () -> ScreenNavigator.switchTab(this, HomeActivity.class));
        buttonConfigs.put(R.id.rt6ip7tocyv,
                () -> ScreenNavigator.switchTab(this, ThuVienBoThe.class));
        buttonConfigs.put(R.id.rdnuknwrpe0j,
                () -> ScreenNavigator.switchTab(this, NhanDienVanBan.class));
        buttonConfigs.put(R.id.rblda5jyx9l9,
                () -> ScreenNavigator.switchTab(this, ProfileActivity.class));

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void openVocabularyDetail() {
        logLifecycle("Opening vocabulary detail");
        ScreenNavigator.open(this, ChiTietTuVung.class);
    }

    /**
     * Handle button press action.
     *
     * @param buttonName Display name of the pressed button
     */
    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed - Search value: " + editTextValue1);
    }
}
