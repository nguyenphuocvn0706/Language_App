package com.example.language_app.utils;

import android.app.Activity;
import android.util.Log;

// Centralized error handling for utility classes.
public final class ErrorHandler {
    private static final String TAG = "ErrorHandler";

    private ErrorHandler() { }

    // Log an error with optional user-facing message.
    public static void logError(String tag, String message) {
        logError(tag, message, null, false, null);
    }

    // Log an error with an exception.
    public static void logError(String tag, String message, Exception exception) {
        logError(tag, message, exception, false, null);
    }

    // Log an error with optional user-facing message.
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

    // Log a warning message.
    public static void logWarning(String tag, String message) {
        Log.w(TAG, "[" + tag + "] " + message);
    }

    // Log a debug message.
    public static void logDebug(String tag, String message) {
        Log.d(TAG, "[" + tag + "] " + message);
    }

    // Handle view not found error.
    public static void handleViewNotFound(Activity activity, int viewId) {
        handleViewNotFound(activity, viewId, "View");
    }

    // Handle view not found error.
    public static void handleViewNotFound(Activity activity, int viewId, String viewType) {
        String message = viewType + " with ID " + viewId + " not found in "
                + activity.getClass().getSimpleName();
        logWarning("ViewBinder", message);
    }

    // Handle image loading error.
    public static void handleImageLoadError(String imageUrl, Exception exception) {
        logError("ImageLoader", "Failed to load image: " + imageUrl, exception);
    }

    // Handle input validation error.
    public static void handleInputError(String fieldName, String errorMessage) {
        logWarning("InputManager", "Input validation failed for " + fieldName
                + ": " + errorMessage);
    }
}
