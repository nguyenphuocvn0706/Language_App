package com.example.language_app.utils

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.util.Log

/**
 * Manages persistence of EditText values across configuration changes (e.g., rotation).
 * Saves and restores input state automatically.
 */
object ViewStateManager {
    private const val TAG = "ViewStateManager"
    private const val STATE_PREFIX = "view_state_"

    /**
     * Save EditText values to a Bundle (typically called from onSaveInstanceState).
     *
     * @param outState The Bundle to save state into
     * @param editTextIds Varargs of EditText resource IDs to save
     * @param activity The Activity context
     */
    fun saveEditTextState(outState: Bundle, activity: Activity, vararg editTextIds: Int) {
        for (id in editTextIds) {
            try {
                val editText = activity.findViewById<EditText>(id)
                if (editText != null) {
                    val text = editText.text.toString()
                    outState.putString("$STATE_PREFIX$id", text)
                    Log.d(TAG, "Saved state for EditText $id: $text")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving state for EditText $id", e)
            }
        }
    }

    /**
     * Restore EditText values from a Bundle (typically called from onCreate with savedInstanceState).
     *
     * @param savedState The Bundle containing saved state (can be null)
     * @param activity The Activity context
     * @param editTextIds Varargs of EditText resource IDs to restore
     */
    fun restoreEditTextState(savedState: Bundle?, activity: Activity, vararg editTextIds: Int) {
        if (savedState == null) return

        for (id in editTextIds) {
            try {
                val text = savedState.getString("$STATE_PREFIX$id")
                if (text != null) {
                    val editText = activity.findViewById<EditText>(id)
                    if (editText != null) {
                        editText.setText(text)
                        Log.d(TAG, "Restored state for EditText $id: $text")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error restoring state for EditText $id", e)
            }
        }
    }
}