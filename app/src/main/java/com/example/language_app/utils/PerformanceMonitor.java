package com.example.language_app.utils;

import android.util.Log;

import java.util.HashMap;
import java.util.Map;

// Optional performance tracking for image loading and view binding operations.
public final class PerformanceMonitor {
    private static final String TAG = "PerformanceMonitor";
    private static final Map<String, Long> operationStartTimes = new HashMap<>();

    private PerformanceMonitor() { }

    // Mark the start of a timed operation.
    public static void startOperation(String operationId) {
        startOperation(operationId, "");
    }

    // Mark the start of a timed operation.
    public static void startOperation(String operationId, String operationName) {
        long startTime = System.currentTimeMillis();
        operationStartTimes.put(operationId, startTime);
        String name = operationName == null || operationName.isEmpty()
                ? "" : " (" + operationName + ")";
        Log.d(TAG, "Operation started" + name + ": " + operationId);
    }

    // End a timed operation and log the duration.
    public static void endOperation(String operationId) {
        endOperation(operationId, 500L);
    }

    // End a timed operation and log the duration.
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

    // Log an image load duration.
    public static void logImageLoadDuration(String imageUrl, long durationMs) {
        String safeUrl = imageUrl == null ? "" : imageUrl;
        String truncatedUrl = safeUrl.length() > 40 ? safeUrl.substring(0, 40) + "..." : safeUrl;
        Log.d(TAG, "Image loaded in " + durationMs + "ms: " + truncatedUrl);
    }

    // Log a view binding duration.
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
