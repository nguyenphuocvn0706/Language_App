package com.example.language_app.utils;

import android.app.Activity;
import android.widget.ImageView;

import java.util.List;

/** Hiển thị ảnh tĩnh được đóng gói trong ứng dụng. */
public final class ImageLoaderUtil {
    private ImageLoaderUtil() { }

    public static final class ImageConfig {
        public final ImageView imageView;
        public final int drawableRes;

        public ImageConfig(ImageView imageView, int drawableRes) {
            this.imageView = imageView;
            this.drawableRes = drawableRes;
        }
    }

    public static void loadImage(Activity activity, int drawableRes, ImageView imageView) {
        if (imageView != null) {
            imageView.setImageResource(drawableRes);
        }
    }

    public static void loadImages(Activity activity, List<ImageConfig> imageConfigs) {
        for (ImageConfig config : imageConfigs) {
            if (config != null && config.imageView != null) {
                config.imageView.setImageResource(config.drawableRes);
            }
        }
    }
}
