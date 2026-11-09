package com.example.language_app.utils

import android.app.Activity
import android.util.Log

/**
 * Centralized error handling for utility classes.
 * Provides logging and optional user feedback mechanisms.
 */
object ErrorHandler {
    private const val TAG = "ErrorHandler"

    /**
     * Log an error with optional user-facing message.
     *
     * @param tag The log tag (usually the calling utility class name)
     * @param message The error message
     * @param exception Optional exception object for stack trace
     * @param showUserMessage Whether to show a Toast to the user
     * @param activity Optional activity for Toast display
     */
    fun logError(
        tag: String,
        message: String,
        exception: Exception? = null,
        showUserMessage: Boolean = false,
        activity: Activity? = null
    ) {
        val fullMessage = "[$tag] $message"
        if (exception != null) {
            Log.e(TAG, fullMessage, exception)
        } else {
            Log.e(TAG, fullMessage)
        }

        if (showUserMessage && activity != null) {
            // Could integrate with Toast/Snackbar here in future
            Log.i(TAG, "Error displayed to user: $message")
        }
    }

    /**
     * Log a warning message.
     *
     * @param tag The log tag
     * @param message The warning message
     */
    fun logWarning(tag: String, message: String) {
        Log.w(TAG, "[$tag] $message")
    }

    /**
     * Log a debug message.
     *
     * @param tag The log tag
     * @param message The debug message
     */
    fun logDebug(tag: String, message: String) {
        Log.d(TAG, "[$tag] $message")
    }

    /**
     * Handle view not found error.
     *
     * @param activity The activity where view was not found
     * @param viewId The resource ID of the missing view
     * @param viewType Description of view type (e.g., "Button", "ImageView")
     */
    fun handleViewNotFound(activity: Activity, viewId: Int, viewType: String = "View") {
        val message = "$viewType with ID $viewId not found in ${activity.javaClass.simpleName}"
        logWarning("ViewBinder", message)
    }

    /**
     * Handle image loading error.
     *
     * @param imageUrl The URL that failed to load
     * @param exception The exception that occurred
     */
    fun handleImageLoadError(imageUrl: String, exception: Exception) {
        logError("ImageLoader", "Failed to load image: $imageUrl", exception)
    }

    /**
     * Handle input validation error.
     *
     * @param fieldName The name of the input field
     * @param errorMessage The validation error message
     */
    fun handleInputError(fieldName: String, errorMessage: String) {
        logWarning("InputManager", "Input validation failed for $fieldName: $errorMessage")
    }
}