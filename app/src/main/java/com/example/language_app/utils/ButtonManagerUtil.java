package com.example.language_app.utils;

import android.app.Activity;
import android.util.Log;
import android.view.View;

import java.util.Map;

public final class ButtonManagerUtil {
    private static final String TAG = "ButtonManagerUtil";

    private ButtonManagerUtil() { }

    /**
     * Setup click listeners for multiple buttons.
     * Each button ID is mapped to its click callback action.
     *
     * @param activity The Activity context
     * @param buttonConfigs Map of button view ID to click listener callback
     */
    public static void setupButtons(Activity activity, Map<Integer, Runnable> buttonConfigs) {
        for (Map.Entry<Integer, Runnable> entry : buttonConfigs.entrySet()) {
            int buttonId = entry.getKey();
            Runnable callback = entry.getValue();
            try {
                View button = activity.findViewById(buttonId);
                if (button != null) {
                    button.setOnClickListener(v -> {
                        Log.d(TAG, "Button " + buttonId + " clicked");
                        callback.run();
                    });
                    Log.d(TAG, "Successfully setup button listener for ID " + buttonId);
                } else {
                    Log.w(TAG, "Button with ID " + buttonId + " not found in "
                            + activity.getClass().getSimpleName());
                }
            } catch (Exception error) {
                Log.e(TAG, "Error setting up button listener for ID " + buttonId, error);
            }
        }
    }

    /**
     * Setup a single button click listener.
     *
     * @param activity The Activity context
     * @param buttonId The resource ID of the button
     * @param callback The action to perform on click
     */
    public static void setupButton(Activity activity, int buttonId, Runnable callback) {
        java.util.Map<Integer, Runnable> configs = new java.util.HashMap<>();
        configs.put(buttonId, callback);
        setupButtons(activity, configs);
    }

    /**
     * Remove click listener from a button.
     *
     * @param activity The Activity context
     * @param buttonId The resource ID of the button
     */
    public static void removeButtonListener(Activity activity, int buttonId) {
        try {
            View button = activity.findViewById(buttonId);
            if (button != null) {
                button.setOnClickListener(null);
                Log.d(TAG, "Removed click listener from button ID " + buttonId);
            }
        } catch (Exception error) {
            Log.e(TAG, "Error removing button listener for ID " + buttonId, error);
        }
    }
}
