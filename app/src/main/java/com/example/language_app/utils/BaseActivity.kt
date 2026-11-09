package com.example.language_app.utils

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity

/**
 * Base Activity class with common initialization logic.
 * Eliminates duplicate onCreate() code across multiple Activity classes.
 *
 * Subclasses only need to call setContentView() in onCreate(); [setupUI] is invoked
 * automatically right after the content view has been attached. This guarantees that
 * findViewById() inside [setupUI] always returns valid views.
 */
abstract class BaseActivity : AppCompatActivity() {
    private val tag: String = javaClass.simpleName
    private var uiReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(tag, "onCreate()")
    }

    /**
     * Called by the framework whenever the content view changes.
     * setupUI() runs after the subclass has called setContentView().
     */
    override fun onContentChanged() {
        super.onContentChanged()
        if (uiReady) return
        uiReady = true
        Log.d(tag, "Content view attached, running setupUI()")
        setupUI()
    }

    /**
     * Abstract method for subclasses to implement their UI setup logic.
     * Called once, after setContentView() has been called by the subclass.
     */
    protected abstract fun setupUI()

    override fun onDestroy() {
        super.onDestroy()
        Log.d(tag, "onDestroy()")
    }

    /**
     * Convenience method to log activity lifecycle events.
     *
     * @param message The message to log
     */
    protected fun logLifecycle(message: String) {
        Log.d(tag, message)
    }
}
