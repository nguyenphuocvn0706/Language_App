package com.example.language_app.utils

import android.app.Activity
import android.view.View
import android.util.Log

object ButtonManagerUtil {
    private const val TAG = "ButtonManagerUtil"

    /**
     * Setup click listeners for multiple buttons.
     * Each button ID is mapped to its click callback action.
     *
     * @param activity The Activity context
     * @param buttonConfigs Map of button view ID to click listener callback
     */
    fun setupButtons(activity: Activity, buttonConfigs: Map<Int, () -> Unit>) {
        for ((buttonId, callback) in buttonConfigs) {
            try {
                val button = activity.findViewById<View>(buttonId)
                if (button != null) {
                    button.setOnClickListener {
                        Log.d(TAG, "Button $buttonId clicked")
                        callback.invoke()
                    }
                    Log.d(TAG, "Successfully setup button listener for ID $buttonId")
                } else {
                    Log.w(TAG, "Button with ID $buttonId not found in ${activity.javaClass.simpleName}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error setting up button listener for ID $buttonId", e)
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
    fun setupButton(activity: Activity, buttonId: Int, callback: () -> Unit) {
        setupButtons(activity, mapOf(buttonId to callback))
    }

    /**
     * Remove click listener from a button.
     *
     * @param activity The Activity context
     * @param buttonId The resource ID of the button
     */
    fun removeButtonListener(activity: Activity, buttonId: Int) {
        try {
            val button = activity.findViewById<View>(buttonId)
            if (button != null) {
                button.setOnClickListener(null)
                Log.d(TAG, "Removed click listener from button ID $buttonId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error removing button listener for ID $buttonId", e)
        }
    }
}