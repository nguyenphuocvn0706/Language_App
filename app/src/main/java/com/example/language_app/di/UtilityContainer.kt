package com.example.language_app.di

import android.app.Activity
import com.example.language_app.utils.ImageLoaderUtil
import com.example.language_app.utils.ButtonManagerUtil
import com.example.language_app.utils.InputManagerUtil
import com.example.language_app.utils.ErrorHandler
import com.example.language_app.utils.AnalyticsLogger

/**
 * Simple dependency container for utility classes.
 * Provides singleton-like access to utility objects.
 * Can be extended for more complex dependency injection.
 */
object UtilityContainer {

    /**
     * Get the ImageLoaderUtil instance.
     * @return ImageLoaderUtil singleton
     */
    fun getImageLoader(): Any {
        return ImageLoaderUtil
    }

    /**
     * Get the ButtonManagerUtil instance.
     * @return ButtonManagerUtil singleton
     */
    fun getButtonManager(): Any {
        return ButtonManagerUtil
    }

    /**
     * Get the InputManagerUtil instance.
     * @return InputManagerUtil singleton
     */
    fun getInputManager(): Any {
        return InputManagerUtil
    }

    /**
     * Get the ErrorHandler instance.
     * @return ErrorHandler singleton
     */
    fun getErrorHandler(): Any {
        return ErrorHandler
    }

    /**
     * Get the AnalyticsLogger instance.
     * @return AnalyticsLogger singleton
     */
    fun getAnalyticsLogger(): Any {
        return AnalyticsLogger
    }

    /**
     * Initialize all utilities (called from Application.onCreate()).
     */
    fun initialize() {
        // Perform any global initialization if needed
        // e.g., configure Glide, setup error handlers, etc.
    }

    /**
     * Cleanup all utilities (called from Application.onTerminate()).
     */
    fun cleanup() {
        // Perform cleanup operations
        // e.g., clear caches, close connections, etc.
    }
}