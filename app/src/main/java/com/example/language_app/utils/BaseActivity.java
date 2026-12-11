package com.example.language_app.utils;

import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import com.example.language_app.AppNotice;

/**
 * Base Activity class with common initialization logic.
 * Eliminates duplicate onCreate() code across multiple Activity classes.
 *
 * <p>Subclasses only need to call setContentView() in onCreate(); {@link #setupUI()} is invoked
 * automatically right after the content view has been attached. This guarantees that
 * findViewById() inside {@link #setupUI()} always returns valid views.
 */
public abstract class BaseActivity extends AppCompatActivity {
    private final String tag = getClass().getSimpleName();
    private boolean uiReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(tag, "onCreate()");
    }

    /**
     * Called by the framework whenever the content view changes.
     * setupUI() runs after the subclass has called setContentView().
     */
    @Override
    public void onContentChanged() {
        super.onContentChanged();
        if (uiReady) return;
        uiReady = true;
        Log.d(tag, "Content view attached, running setupUI()");
        setupUI();
    }

    /**
     * Abstract method for subclasses to implement their UI setup logic.
     * Called once, after setContentView() has been called by the subclass.
     */
    protected abstract void setupUI();

    @Override
    protected void onResume() {
        super.onResume();
        AppNotice.showPending(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(tag, "onDestroy()");
    }

    /**
     * Convenience method to log activity lifecycle events.
     *
     * @param message The message to log
     */
    protected void logLifecycle(String message) {
        Log.d(tag, message);
    }
}
