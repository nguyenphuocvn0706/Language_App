package com.example.language_app.utils;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;

// Manages persistence of EditText values across configuration changes (e.g., rotation).
public final class ViewStateManager {
    private static final String TAG = "ViewStateManager";
    private static final String STATE_PREFIX = "view_state_";

    private ViewStateManager() { }

    // Save EditText values to a Bundle (typically called from onSaveInstanceState).
    public static void saveEditTextState(Bundle outState, Activity activity, int... editTextIds) {
        for (int id : editTextIds) {
            try {
                EditText editText = activity.findViewById(id);
                if (editText != null) {
                    String text = editText.getText().toString();
                    outState.putString(STATE_PREFIX + id, text);
                    Log.d(TAG, "Saved state for EditText " + id + ": " + text);
                }
            } catch (Exception error) {
                Log.e(TAG, "Error saving state for EditText " + id, error);
            }
        }
    }

    // Restore EditText values from a Bundle (typically called from onCreate with.
    public static void restoreEditTextState(Bundle savedState, Activity activity,
                                            int... editTextIds) {
        if (savedState == null) return;

        for (int id : editTextIds) {
            try {
                String text = savedState.getString(STATE_PREFIX + id);
                if (text != null) {
                    EditText editText = activity.findViewById(id);
                    if (editText != null) {
                        editText.setText(text);
                        Log.d(TAG, "Restored state for EditText " + id + ": " + text);
                    }
                }
            } catch (Exception error) {
                Log.e(TAG, "Error restoring state for EditText " + id, error);
            }
        }
    }
}
