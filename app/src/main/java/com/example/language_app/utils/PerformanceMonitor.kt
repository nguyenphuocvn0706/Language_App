package com.example.language_app.utils

import android.util.Log
import java.util.concurrent.TimeUnit

/**
 * Optional performance tracking for image loading and view binding operations.
 * Logs time taken for various UI operations to help identify performance bottlenecks.
 */
object PerformanceMonitor {
    private const val TAG = "PerformanceMonitor"
    private val operationStartTimes = mutableMapOf<String, Long>()

    /**
     * Mark the start of a timed operation.
     *
     * @param operationId Unique identifier for this operation
     * @param operationName Human-readable name of the operation
     */
    fun startOperation(operationId: String, operationName: String = "") {
        val startTime = System.currentTimeMillis()
        operationStartTimes[operationId] = startTime
        val name = if (operationName.isNotEmpty()) " ($operationName)" else ""
        Log.d(TAG, "Operation started$name: $operationId")
    }

    /**
     * End a timed operation and log the duration.
     *
     * @param operationId Unique identifier for the operation (must match a previous startOperation call)
     * @param warningThresholdMs Log a warning if operation took longer than this many milliseconds
     */
    fun endOperation(operationId: String, warningThresholdMs: Long = 500) {
        val startTime = operationStartTimes[operationId]
        if (startTime == null) {
            Log.w(TAG, "No start time found for operation: $operationId")
            return
        }

        val endTime = System.currentTimeMillis()
        val durationMs = endTime - startTime
        operationStartTimes.remove(operationId)

        if (durationMs > warningThresholdMs) {
            Log.w(TAG, "Operation took ${durationMs}ms (exceeds ${warningThresholdMs}ms threshold): $operationId")
        } else {
            Log.d(TAG, "Operation completed in ${durationMs}ms: $operationId")
        }
    }

    /**
     * Log an image load duration.
     *
     * @param imageUrl The URL of the image loaded
     * @param durationMs Time taken to load in milliseconds
     */
    fun logImageLoadDuration(imageUrl: String, durationMs: Long) {
        val truncatedUrl = if (imageUrl.length > 40) imageUrl.substring(0, 40) + "..." else imageUrl
        Log.d(TAG, "Image loaded in ${durationMs}ms: $truncatedUrl")
    }

    /**
     * Log a view binding duration.
     *
     * @param viewId The resource ID of the view
     * @param durationMs Time taken to bind in milliseconds
     */
    fun logViewBindingDuration(viewId: Int, durationMs: Long) {
        Log.d(TAG, "View binding completed in ${durationMs}ms for ID: $viewId")
    }

    /**
     * Clear all tracked operations.
     */
    fun clearAll() {
        operationStartTimes.clear()
        Log.d(TAG, "All tracked operations cleared")
    }
}