package com.example.language_app.utils;

import android.util.Log;

/**
 * Optional analytics logging for tracking user interactions.
 * Does not interfere with existing button callbacks or functionality.
 */
public final class AnalyticsLogger {
    private static final String TAG = "AnalyticsLogger";

    private AnalyticsLogger() { }

    /**
     * Log a button click event.
     *
     * @param activityName The Activity where the button was clicked
     * @param buttonId The resource ID of the button
     */
    public static void logButtonClick(String activityName, int buttonId) {
        logButtonClick(activityName, buttonId, "");
    }

    /**
     * Log a button click event.
     *
     * @param activityName The Activity where the button was clicked
     * @param buttonId The resource ID of the button
     * @param metadata Optional additional information about the event
     */
    public static void logButtonClick(String activityName, int buttonId, String metadata) {
        String extra = metadata == null || metadata.isEmpty() ? "" : ", " + metadata;
        String message = "Button clicked - Activity: " + activityName
                + ", Button ID: " + buttonId + extra;
        Log.i(TAG, message);
    }

    /**
     * Log a text input change event.
     *
     * @param activityName The Activity where text was changed
     * @param fieldId The resource ID of the input field
     * @param textLength The length of the new text (not the actual text for privacy)
     */
    public static void logInputChange(String activityName, int fieldId, int textLength) {
        Log.i(TAG, "Input changed - Activity: " + activityName
                + ", Field ID: " + fieldId + ", Text length: " + textLength);
    }

    /**
     * Log an image load event.
     *
     * @param activityName The Activity where image was loaded
     * @param imageViewId The resource ID of the ImageView
     * @param imageUrl The URL of the image (truncated for logging)
     * @param success Whether the image loaded successfully
     */
    public static void logImageLoad(String activityName, int imageViewId,
                                    String imageUrl, boolean success) {
        String status = success ? "SUCCESS" : "FAILED";
        String safeUrl = imageUrl == null ? "" : imageUrl;
        String truncatedUrl = safeUrl.length() > 50 ? safeUrl.substring(0, 50) + "..." : safeUrl;
        Log.i(TAG, "Image load [" + status + "] - Activity: " + activityName
                + ", View ID: " + imageViewId + ", URL: " + truncatedUrl);
    }

    /**
     * Log a screen view event.
     *
     * @param activityName The Activity name
     */
    public static void logScreenView(String activityName) {
        Log.i(TAG, "Screen viewed - Activity: " + activityName);
    }
}
