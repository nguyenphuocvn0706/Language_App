package com.example.language_app.extensions

import android.app.Activity
import android.widget.Toast
import android.util.Log

/**
 * Extension functions for Activity to provide convenient utility methods.
 */

/**
 * Show a Toast message.
 *
 * @param message The message to display
 * @param duration Toast.LENGTH_SHORT or Toast.LENGTH_LONG
 */
fun Activity.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    try {
        Toast.makeText(this, message, duration).show()
        Log.d("ActivityExt", "Toast shown: $message")
    } catch (e: Exception) {
        Log.e("ActivityExt", "Error showing Toast", e)
    }
}

/**
 * Log a message to Logcat.
 *
 * @param tag The log tag
 * @param message The message to log
 */
fun Activity.logDebug(tag: String, message: String) {
    Log.d(tag, "[${this.javaClass.simpleName}] $message")
}

/**
 * Log an error message to Logcat.
 *
 * @param tag The log tag
 * @param message The error message
 * @param exception Optional exception for stack trace
 */
fun Activity.logError(tag: String, message: String, exception: Exception? = null) {
    if (exception != null) {
        Log.e(tag, "[${this.javaClass.simpleName}] $message", exception)
    } else {
        Log.e(tag, "[${this.javaClass.simpleName}] $message")
    }
}