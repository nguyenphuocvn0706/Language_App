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
 * Ôn Thể Mát Từ (Word Flashcard) Activity
 * Displays flashcard-based learning exercise focused on word vocabulary.
 */
public class OnTheMatTu extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_on_the_mat_tu);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        setupAllButtons();
    }

    /**
     * Load all flashcard images.
     */
    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.r65k4koeayab,
                R.id.rled6vjydzw8,
                R.id.r5uzbubwet4p,
                R.id.rofhchvrk8e9,
                R.id.r15jqpds5guu,
                R.id.rwcxb0ybph7m,
                R.id.rgxkf8jkpj4n
        };
        int[] drawables = {
                R.drawable.figma_vw11pb6j,
                R.drawable.figma_zxc4rrmg,
                R.drawable.figma_8lrqwwl0,
                R.drawable.figma_65eyy3jr,
                R.drawable.figma_eihmdgd3,
                R.drawable.figma_vrcv8d0d,
                R.drawable.figma_bpj7pz1k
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
        buttonConfigs.put(R.id.rled6vjydzw8, this::finish);
        buttonConfigs.put(R.id.rzaypz371qv, () -> onButtonPressed("Card category"));
        buttonConfigs.put(R.id.ruljyxhlpoi, () -> {
            logLifecycle("Flipping card to meaning side");
            ScreenNavigator.open(this, OnTheMatNghia.class);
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
