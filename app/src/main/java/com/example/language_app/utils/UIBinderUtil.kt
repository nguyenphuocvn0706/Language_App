package com.example.language_app.utils

import android.app.Activity
import android.view.View
import android.util.Log

object UIBinderUtil {
    private const val TAG = "UIBinderUtil"

    /**
     * Safe findViewById wrapper with null checks and error logging.
     * Prevents NullPointerException crashes by validating view existence.
     *
     * @param activity The Activity context
     * @param viewId The resource ID of the view to find
     * @return The View if found, null otherwise
     */
    fun <T : View> findViewById(activity: Activity, viewId: Int): T? {
        return try {
            val view = activity.findViewById<T>(viewId)
            if (view == null) {
                Log.w(TAG, "View with ID $viewId not found in ${activity.javaClass.simpleName}")
            }
            view
        } catch (e: Exception) {
            Log.e(TAG, "Error finding view with ID $viewId", e)
            null
        }
    }

    /**
     * Batch findViewById for multiple views with error logging.
     *
     * @param activity The Activity context
     * @param viewIds Varargs of resource IDs
     * @return Map of viewId to View (null values included for missing views)
     */
    fun bindMultipleViews(activity: Activity, vararg viewIds: Int): Map<Int, View?> {
        val viewMap = mutableMapOf<Int, View?>()
        for (id in viewIds) {
            viewMap[id] = activity.findViewById<View>(id)?.also {
                Log.d(TAG, "Successfully bound view ID $id")
            } ?: run {
                Log.w(TAG, "Failed to bind view ID $id in ${activity.javaClass.simpleName}")
                null
            }
        }
        return viewMap
    }
}