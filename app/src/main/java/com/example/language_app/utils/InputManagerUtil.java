package com.example.language_app.utils;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.EditText;

import java.util.Map;

public final class InputManagerUtil {
    private static final String TAG = "InputManagerUtil";

    private InputManagerUtil() { }

    /** Callback invoked when the watched EditText text changes. */
    public interface OnTextChanged {
        void onTextChanged(String text);
    }

    /**
     * Setup a TextWatcher on an EditText with value tracking.
     * Provides callbacks for text change events.
     *
     * @param activity The Activity context
     * @param editTextId The resource ID of the EditText
     * @param onTextChanged Callback when text changes; receives the new text
     */
    public static void setupTextWatcher(Activity activity, int editTextId,
                                        OnTextChanged onTextChanged) {
        try {
            EditText editText = activity.findViewById(editTextId);
            if (editText != null) {
                editText.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                        // before Text Changed
                    }

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        String newText = s == null ? "" : s.toString();
                        Log.d(TAG, "Text changed in EditText " + editTextId + ": " + newText);
                        onTextChanged.onTextChanged(newText);
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                        // after Text Changed
                    }
                });
                Log.d(TAG, "Successfully setup TextWatcher for EditText ID " + editTextId);
            } else {
                Log.w(TAG, "EditText with ID " + editTextId + " not found in "
                        + activity.getClass().getSimpleName());
            }
        } catch (Exception error) {
            Log.e(TAG, "Error setting up TextWatcher for EditText ID " + editTextId, error);
        }
    }

    /**
     * Setup multiple TextWatchers on multiple EditText fields.
     *
     * @param activity The Activity context
     * @param editTextConfigs Map of EditText ID to onTextChanged callback
     */
    public static void setupTextWatchers(Activity activity,
                                         Map<Integer, OnTextChanged> editTextConfigs) {
        for (Map.Entry<Integer, OnTextChanged> entry : editTextConfigs.entrySet()) {
            setupTextWatcher(activity, entry.getKey(), entry.getValue());
        }
    }

    /**
     * Get the current text value from an EditText.
     *
     * @param activity The Activity context
     * @param editTextId The resource ID of the EditText
     * @return The current text or empty string if not found
     */
    public static String getTextValue(Activity activity, int editTextId) {
        try {
            EditText editText = activity.findViewById(editTextId);
            return editText == null || editText.getText() == null
                    ? "" : editText.getText().toString();
        } catch (Exception error) {
            Log.e(TAG, "Error getting text value from EditText ID " + editTextId, error);
            return "";
        }
    }

    /**
     * Set the text value of an EditText programmatically.
     *
     * @param activity The Activity context
     * @param editTextId The resource ID of the EditText
     * @param text The text to set
     */
    public static void setTextValue(Activity activity, int editTextId, String text) {
        try {
            EditText editText = activity.findViewById(editTextId);
            if (editText != null) {
                editText.setText(text);
                Log.d(TAG, "Successfully set text value for EditText ID " + editTextId);
            } else {
                Log.w(TAG, "EditText with ID " + editTextId + " not found");
            }
        } catch (Exception error) {
            Log.e(TAG, "Error setting text value for EditText ID " + editTextId, error);
        }
    }
}
