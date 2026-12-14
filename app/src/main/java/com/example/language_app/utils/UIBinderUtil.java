package com.example.language_app.utils;

import android.app.Activity;
import android.util.Log;
import android.view.View;

import java.util.LinkedHashMap;
import java.util.Map;

public final class UIBinderUtil {
    private static final String TAG = "UIBinderUtil";

    private UIBinderUtil() { }

    // Safe findViewById wrapper with null checks and error logging.
    public static <T extends View> T findViewById(Activity activity, int viewId) {
        try {
            T view = activity.findViewById(viewId);
            if (view == null) {
                Log.w(TAG, "View with ID " + viewId + " not found in "
                        + activity.getClass().getSimpleName());
            }
            return view;
        } catch (Exception error) {
            Log.e(TAG, "Error finding view with ID " + viewId, error);
            return null;
        }
    }

    // Batch findViewById for multiple views with error logging.
    public static Map<Integer, View> bindMultipleViews(Activity activity, int... viewIds) {
        Map<Integer, View> viewMap = new LinkedHashMap<>();
        for (int id : viewIds) {
            View view = activity.findViewById(id);
            viewMap.put(id, view);
            if (view != null) {
                Log.d(TAG, "Successfully bound view ID " + id);
            } else {
                Log.w(TAG, "Failed to bind view ID " + id + " in "
                        + activity.getClass().getSimpleName());
            }
        }
        return viewMap;
    }
}
