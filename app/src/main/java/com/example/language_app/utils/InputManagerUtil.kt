package com.example.language_app.utils

import android.app.Activity
import android.widget.EditText
import android.text.TextWatcher
import android.text.Editable
import android.util.Log

object InputManagerUtil {
    private const val TAG = "InputManagerUtil"

    /**
     * Setup a TextWatcher on an EditText with value tracking.
     * Provides callbacks for text change events.
     *
     * @param activity The Activity context
     * @param editTextId The resource ID of the EditText
     * @param onTextChanged Callback when text changes; receives the new text
     */
    fun setupTextWatcher(
        activity: Activity,
        editTextId: Int,
        onTextChanged: (String) -> Unit
    ) {
        try {
            val editText = activity.findViewById<EditText>(editTextId)
            if (editText != null) {
                editText.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                        // before Text Changed
                    }

                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        val newText = s.toString()
                        Log.d(TAG, "Text changed in EditText $editTextId: $newText")
                        onTextChanged.invoke(newText)
                    }

                    override fun afterTextChanged(s: Editable?) {
                        // after Text Changed
                    }
                })
                Log.d(TAG, "Successfully setup TextWatcher for EditText ID $editTextId")
            } else {
                Log.w(TAG, "EditText with ID $editTextId not found in ${activity.javaClass.simpleName}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up TextWatcher for EditText ID $editTextId", e)
        }
    }

    /**
     * Setup multiple TextWatchers on multiple EditText fields.
     *
     * @param activity The Activity context
     * @param editTextConfigs Map of EditText ID to onTextChanged callback
     */
    fun setupTextWatchers(
        activity: Activity,
        editTextConfigs: Map<Int, (String) -> Unit>
    ) {
        for ((editTextId, callback) in editTextConfigs) {
            setupTextWatcher(activity, editTextId, callback)
        }
    }

    /**
     * Get the current text value from an EditText.
     *
     * @param activity The Activity context
     * @param editTextId The resource ID of the EditText
     * @return The current text or empty string if not found
     */
    fun getTextValue(activity: Activity, editTextId: Int): String {
        return try {
            val editText = activity.findViewById<EditText>(editTextId)
            editText?.text?.toString() ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Error getting text value from EditText ID $editTextId", e)
            ""
        }
    }

    /**
     * Set the text value of an EditText programmatically.
     *
     * @param activity The Activity context
     * @param editTextId The resource ID of the EditText
     * @param text The text to set
     */
    fun setTextValue(activity: Activity, editTextId: Int, text: String) {
        try {
            val editText = activity.findViewById<EditText>(editTextId)
            if (editText != null) {
                editText.setText(text)
                Log.d(TAG, "Successfully set text value for EditText ID $editTextId")
            } else {
                Log.w(TAG, "EditText with ID $editTextId not found")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting text value for EditText ID $editTextId", e)
        }
    }
}