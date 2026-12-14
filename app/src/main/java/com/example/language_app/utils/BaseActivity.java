package com.example.language_app.utils;

import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import com.example.language_app.AppNotice;

// Base Activity class with common initialization logic.
public abstract class BaseActivity extends AppCompatActivity {
    private final String tag = getClass().getSimpleName();
    private boolean uiReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(tag, "onCreate()");
    }

    // Called by the framework whenever the content view changes.
    @Override
    public void onContentChanged() {
        super.onContentChanged();
        if (uiReady) return;
        uiReady = true;
        Log.d(tag, "Content view attached, running setupUI()");
        setupUI();
    }

    // Abstract method for subclasses to implement their UI setup logic.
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

    // Convenience method to log activity lifecycle events.
    protected void logLifecycle(String message) {
        Log.d(tag, message);
    }
}
