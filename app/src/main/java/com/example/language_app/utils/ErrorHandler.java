package com.example.language_app.utils;

import android.app.Activity;
import android.util.Log;

/**
 * Centralized error handling for utility classes.
 * Provides logging and optional user feedback mechanisms.
 */
public final class ErrorHandler {
    private static final String TAG = "ErrorHandler";

    private ErrorHandler() { }

    /**
     * Log an error with optional user-facing message.
     *
     * @param tag The log tag (usually the calling utility class name)
     * @param message The error message
     */
    public static void logError(String tag, String message) {
        logError(tag, message, null, false, null);
    }

    /**
     * Log an error with an exception.
     *
     * @param tag The log tag (usually the calling utility class name)
     * @param message The error message
     * @param exception Exception object for stack trace
     */
    public static void logError(String tag, String message, Exception exception) {
        logError(tag, message, exception, false, null);
    }

    /**
     * Log an error with optional user-facing message.
     *
     * @param tag The log tag (usually the calling utility class name)
     * @param message The error message
     * @param exception Optional exception object for stack trace
     * @param showUserMessage Whether to show a Toast to the user
     * @param activity Optional activity for Toast display
     */
    public static void logError(String tag, String message, Exception exception,
                                boolean showUserMessage, Activity activity) {
        String fullMessage = "[" + tag + "] " + message;
        if (exception != null) {
            Log.e(TAG, fullMessage, exception);
        } else {
            Log.e(TAG, fullMessage);
        }

        if (showUserMessage && activity != null) {
            // Could integrate with Toast/Snackbar here in future
            Log.i(TAG, "Error displayed to user: " + message);
        }
    }

    /**
     * Log a warning message.
     *
     * @param tag The log tag
     * @param message The warning message
     */
    public static void logWarning(String tag, String message) {
        Log.w(TAG, "[" + tag + "] " + message);
    }

    /**
     * Log a debug message.
     *
     * @param tag The log tag
     * @param message The debug message
     */
    public static void logDebug(String tag, String message) {
        Log.d(TAG, "[" + tag + "] " + message);
    }

    /**
     * Handle view not found error.
     *
     * @param activity The activity where view was not found
     * @param viewId The resource ID of the missing view
     */
    public static void handleViewNotFound(Activity activity, int viewId) {
        handleViewNotFound(activity, viewId, "View");
    }

    /**
     * Handle view not found error.
     *
     * @param activity The activity where view was not found
     * @param viewId The resource ID of the missing view
     * @param viewType Description of view type (e.g., "Button", "ImageView")
     */
    public static void handleViewNotFound(Activity activity, int viewId, String viewType) {
        String message = viewType + " with ID " + viewId + " not found in "
                + activity.getClass().getSimpleName();
        logWarning("ViewBinder", message);
    }

    /**
     * Handle image loading error.
     *
     * @param imageUrl The URL that failed to load
     * @param exception The exception that occurred
     */
    public static void handleImageLoadError(String imageUrl, Exception exception) {
        logError("ImageLoader", "Failed to load image: " + imageUrl, exception);
    }

    /**
     * Handle input validation error.
     *
     * @param fieldName The name of the input field
     * @param errorMessage The validation error message
     */
    public static void handleInputError(String fieldName, String errorMessage) {
        logWarning("InputManager", "Input validation failed for " + fieldName
                + ": " + errorMessage);
    }
}
