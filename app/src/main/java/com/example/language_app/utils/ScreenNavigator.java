package com.example.language_app.utils;

import android.app.Activity;
import android.content.Intent;

/**
 * Central navigation helper matching the Figma prototype flow.
 *
 * <p>{@link #open} keeps the current screen on the back stack (used for detail screens).
 * {@link #switchTab} behaves like the prototype's bottom navigation: it brings the
 * target tab to the front and closes the current screen.
 */
public final class ScreenNavigator {
    private ScreenNavigator() { }

    public static void open(Activity activity, Class<?> target) {
        activity.startActivity(new Intent(activity, target));
    }

    public static void switchTab(Activity activity, Class<?> target) {
        if (activity.getClass() == target) return;
        Intent intent = new Intent(activity, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        activity.finish();
    }
}
