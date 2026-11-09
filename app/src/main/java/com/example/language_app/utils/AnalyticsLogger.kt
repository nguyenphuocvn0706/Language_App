package com.example.language_app.utils

import android.util.Log

/**
 * Optional analytics logging for tracking user interactions.
 * Does not interfere with existing button callbacks or functionality.
 */
object AnalyticsLogger {
    private const val TAG = "AnalyticsLogger"

    /**
     * Log a button click event.
     *
     * @param activityName The Activity where the button was clicked
     * @param buttonId The resource ID of the button
     * @param metadata Optional additional information about the event
     */
    fun logButtonClick(activityName: String, buttonId: Int, metadata: String = "") {
        val message = "Button clicked - Activity: $activityName, Button ID: $buttonId${if (metadata.isNotEmpty()) ", $metadata" else ""}"
        Log.i(TAG, message)
    }

    /**
     * Log a text input change event.
     *
     * @param activityName The Activity where text was changed
     * @param fieldId The resource ID of the input field
     * @param textLength The length of the new text (not the actual text for privacy)
     */
    fun logInputChange(activityName: String, fieldId: Int, textLength: Int) {
        Log.i(TAG, "Input changed - Activity: $activityName, Field ID: $fieldId, Text length: $textLength")
    }

    /**
     * Log an image load event.
     *
     * @param activityName The Activity where image was loaded
     * @param imageViewId The resource ID of the ImageView
     * @param imageUrl The URL of the image (truncated for logging)
     * @param success Whether the image loaded successfully
     */
    fun logImageLoad(activityName: String, imageViewId: Int, imageUrl: String, success: Boolean) {
        val status = if (success) "SUCCESS" else "FAILED"
        val truncatedUrl = if (imageUrl.length > 50) imageUrl.substring(0, 50) + "..." else imageUrl
        Log.i(TAG, "Image load [$status] - Activity: $activityName, View ID: $imageViewId, URL: $truncatedUrl")
    }

    /**
     * Log a screen view event.
     *
     * @param activityName The Activity name
     */
    fun logScreenView(activityName: String) {
        Log.i(TAG, "Screen viewed - Activity: $activityName")
    }
}