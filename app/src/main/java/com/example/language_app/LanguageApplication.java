package com.example.language_app;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import com.example.language_app.data.GuestStudyProgress;
import com.example.language_app.data.ReadingProgressStore;
import com.example.language_app.data.ListeningProgressStore;
import com.example.language_app.data.SyncManager;
import com.example.language_app.data.StudyReminderScheduler;
import org.json.JSONObject;
import java.util.UUID;

/** Ghi thời gian khi app ở tiền cảnh và thiết bị có Internet. */
public final class LanguageApplication extends Application
        implements Application.ActivityLifecycleCallbacks {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Activity activeActivity;
    private long lastSample;
    private long pendingMillis;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            sample();
            if (activeActivity != null) handler.postDelayed(this, 10000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(this);
        StudyReminderScheduler.schedule(this);
    }

    private void sample() {
        if (activeActivity == null) return;
        long now = SystemClock.elapsedRealtime();
        long elapsed = Math.max(0, now - lastSample);
        lastSample = now;
        if (!hasInternet()) {
            pendingMillis = 0;
            return;
        }
        if (SyncManager.autoEnabled(this)) {
            ReadingProgressStore.maybeAutoSync(activeActivity);
            ListeningProgressStore.maybeAutoSync(activeActivity);
        }
        pendingMillis += elapsed;
        int seconds = (int) Math.min(60, pendingMillis / 1000);
        if (seconds < 1) return;
        pendingMillis -= seconds * 1000L;
        if (getSharedPreferences("auth", MODE_PRIVATE).getString("token", "").isEmpty()) {
            GuestStudyProgress.recordOnlineSeconds(this, seconds);
            return;
        }
        JSONObject body = new JSONObject();
        try {
            body.put("eventId", UUID.randomUUID().toString());
            body.put("seconds", seconds);
        } catch (Exception error) {
            Log.w("OnlineTime", "Không tạo được sự kiện thời gian", error);
            return;
        }
        AuthApi.authenticated(activeActivity, "POST", "/api/study/time", body, (status, response) -> {
            if (status != 201) Log.w("OnlineTime", "Chưa lưu được thời gian: "
                    + response.optString("error", "HTTP " + status));
        });
    }

    private boolean hasInternet() {
        ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) return false;
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(manager.getActiveNetwork());
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    @Override public void onActivityResumed(Activity activity) {
        activeActivity = activity;
        lastSample = SystemClock.elapsedRealtime();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 10000);
        SyncManager.maybeAutoSync(activity);
        if (SyncManager.autoEnabled(this)) {
            ReadingProgressStore.maybeAutoSync(activity);
            ListeningProgressStore.maybeAutoSync(activity);
        }
    }

    @Override public void onActivityPaused(Activity activity) {
        if (activeActivity == activity) {
            sample();
            activeActivity = null;
            handler.removeCallbacks(tick);
        }
    }

    @Override public void onActivityCreated(Activity activity, Bundle state) { }
    @Override public void onActivityStarted(Activity activity) { }
    @Override public void onActivityStopped(Activity activity) { }
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
    @Override public void onActivityDestroyed(Activity activity) { }
}
