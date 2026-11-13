package com.example.language_app.utils;

import android.util.Log;

import java.util.HashMap;
import java.util.Map;

/**
 * Optional performance tracking for image loading and view binding operations.
 * Logs time taken for various UI operations to help identify performance bottlenecks.
 */
public final class PerformanceMonitor {
    private static final String TAG = "PerformanceMonitor";
    private static final Map<String, Long> operationStartTimes = new HashMap<>();

    private PerformanceMonitor() { }

    /**
     * Mark the start of a timed operation.
     *
     * @param operationId Unique identifier for this operation
     */
    public static void startOperation(String operationId) {
        startOperation(operationId, "");
    }

    /**
     * Mark the start of a timed operation.
     *
     * @param operationId Unique identifier for this operation
     * @param operationName Human-readable name of the operation
     */
    public static void startOperation(String operationId, String operationName) {
        long startTime = System.currentTimeMillis();
        operationStartTimes.put(operationId, startTime);
        String name = operationName == null || operationName.isEmpty()
                ? "" : " (" + operationName + ")";
        Log.d(TAG, "Operation started" + name + ": " + operationId);
    }

    /**
     * End a timed operation and log the duration.
     *
     * @param operationId Unique identifier for the operation (must match a previous
     *                    startOperation call)
     */
    public static void endOperation(String operationId) {
        endOperation(operationId, 500L);
    }

    /**
     * End a timed operation and log the duration.
     *
     * @param operationId Unique identifier for the operation (must match a previous
     *                    startOperation call)
     * @param warningThresholdMs Log a warning if operation took longer than this many
     *                           milliseconds
     */
    public static void endOperation(String operationId, long warningThresholdMs) {
        Long startTime = operationStartTimes.get(operationId);
        if (startTime == null) {
            Log.w(TAG, "No start time found for operation: " + operationId);
            return;
        }

        long endTime = System.currentTimeMillis();
        long durationMs = endTime - startTime;
        operationStartTimes.remove(operationId);

        if (durationMs > warningThresholdMs) {
            Log.w(TAG, "Operation took " + durationMs + "ms (exceeds "
                    + warningThresholdMs + "ms threshold): " + operationId);
        } else {
            Log.d(TAG, "Operation completed in " + durationMs + "ms: " + operationId);
        }
    }

    /**
     * Log an image load duration.
     *
     * @param imageUrl The URL of the image loaded
     * @param durationMs Time taken to load in milliseconds
     */
    public static void logImageLoadDuration(String imageUrl, long durationMs) {
        String safeUrl = imageUrl == null ? "" : imageUrl;
        String truncatedUrl = safeUrl.length() > 40 ? safeUrl.substring(0, 40) + "..." : safeUrl;
        Log.d(TAG, "Image loaded in " + durationMs + "ms: " + truncatedUrl);
    }

    /**
     * Log a view binding duration.
     *
     * @param viewId The resource ID of the view
     * @param durationMs Time taken to bind in milliseconds
     */
    public static void logViewBindingDuration(int viewId, long durationMs) {
        Log.d(TAG, "View binding completed in " + durationMs + "ms for ID: " + viewId);
    }

    /**
     * Clear all tracked operations.
     */
    public static void clearAll() {
        operationStartTimes.clear();
        Log.d(TAG, "All tracked operations cleared");
    }
}
