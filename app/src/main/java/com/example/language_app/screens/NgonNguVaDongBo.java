package com.example.language_app.screens;

import android.os.Bundle;
import android.widget.ImageView;

import com.example.language_app.LoginActivity;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ImageLoaderUtil;
import com.example.language_app.utils.ScreenNavigator;

import java.util.HashMap;
import java.util.Map;

/**
 * Ngôn Ngữ Và Đồng Bộ (Language & Sync Settings) Activity
 * Allows users to configure language preferences and synchronization settings.
 */
public class NgonNguVaDongBo extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ngon_ngu_va_dong_bo);
    }

    @Override
    protected void setupUI() {
        loadAllImages();
        setupAllButtons();
    }

    /**
     * Load all settings and UI images.
     */
    private void loadAllImages() {
        int[] imageViewIds = {
                R.id.r6ogup1mw80x,
                R.id.rwj071vqjbw,
                R.id.rjdd3bimdgj,
                R.id.rxtbkkzk6y2,
                R.id.rxmbnb4b3fm8,
                R.id.rf723yf976zp,
                R.id.rsc39119dmy,
                R.id.rczu2tlr3z08,
                R.id.r3jkrptm2ed4,
                R.id.riq86qn09ic,
                R.id.rk7pd0524amh,
                R.id.r7gig3zxqcoc
        };
        int[] drawables = {
                R.drawable.figma_fss83phw,
                R.drawable.figma_sm7l7q4g,
                R.drawable.figma_qr5281p1,
                R.drawable.figma_nv6o1nkt,
                R.drawable.figma_c0k4o6n8,
                R.drawable.figma_zyptfmde,
                R.drawable.figma_w00ni51n,
                R.drawable.figma_2d1tkwgo,
                R.drawable.figma_xi3p9gis,
                R.drawable.figma_ddiinvdl,
                R.drawable.figma_7iollvib,
                R.drawable.figma_eul3rbld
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
        buttonConfigs.put(R.id.rwj071vqjbw, this::finish);
        buttonConfigs.put(R.id.ry7cpw5qynl, () -> onButtonPressed("Language pack"));
        buttonConfigs.put(R.id.riwz1ita11rh, () -> {
            logLifecycle("Opening login for account sync");
            ScreenNavigator.open(this, LoginActivity.class);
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
