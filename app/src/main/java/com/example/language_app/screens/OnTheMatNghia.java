package com.example.language_app.screens;

import android.os.Bundle;
import android.widget.ImageView;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * Ôn Thể Mát Nghĩa (Meaning Flashcard) Activity
 * Displays flashcard-based learning exercise focused on word meanings.
 */
public class OnTheMatNghia extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_on_the_mat_nghia);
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
                R.id.rg3p3ao63bkt,
                R.id.r6p8w0xnxz36,
                R.id.rlh8yr64sfeo,
                R.id.rnid9aoq14p,
                R.id.r3v0264o9y1l,
                R.id.rls202u873so,
                R.id.rt5q5wrnald,
                R.id.rscej497tln
        };
        int[] drawables = {
                R.drawable.figma_pu5zm7vl,
                R.drawable.figma_0obdhwku,
                R.drawable.figma_bsbirqbo,
                R.drawable.figma_1ykuuolw,
                R.drawable.figma_mftubqgt,
                R.drawable.figma_ks5vqsly,
                R.drawable.figma_n82plnwh,
                R.drawable.figma_rsl9gt2t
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
        buttonConfigs.put(R.id.r6p8w0xnxz36, this::finish);
        buttonConfigs.put(R.id.rnryavf1owq8, this::onButtonPressed);

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    /**
     * Handle button press action.
     */
    private void onButtonPressed() {
        System.out.println("Pressed");
        logLifecycle("Button pressed");
    }
}
