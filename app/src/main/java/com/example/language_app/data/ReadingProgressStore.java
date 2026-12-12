package com.example.language_app.data;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.example.language_app.AuthApi;

import org.json.JSONArray;
import org.json.JSONObject;

/** Lưu tiến độ đọc theo tài khoản, giữ hàng đợi ngoại tuyến để gửi lại khi có mạng. */
public final class ReadingProgressStore {
    private static final String PREFS = "reading_progress";
    private static final int LESSON_COUNT = 6;
    private static long lastAutoAttempt;
    private static boolean autoBusy;

    public interface Callback { void onComplete(boolean success); }

    private ReadingProgressStore() { }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String owner(Context context) {
        SharedPreferences auth = context.getSharedPreferences("auth", Context.MODE_PRIVATE);
        String id = auth.getString("user_id", "");
        String token = auth.getString("token", "");
        return token == null || token.isEmpty() || id == null || id.isEmpty()
                ? "guest" : "user_" + id;
    }

    private static String key(Context context, int lessonId, String field) {
        return owner(context) + "_" + lessonId + "_" + field;
    }

    public static int bestScore(Context context, int lessonId) {
        migrateOldProgress(context);
        return prefs(context).getInt(key(context, lessonId, "score"), -1);
    }

    public static void record(Context context, int lessonId, int score) {
        if (lessonId < 1 || lessonId > LESSON_COUNT || score < 0 || score > 3) return;
        migrateOldProgress(context);
        int best = Math.max(score, bestScore(context, lessonId));
        prefs(context).edit()
                .putInt(key(context, lessonId, "score"), best)
                .putBoolean(key(context, lessonId, "pending"), true)
                .apply();
    }

    private static void migrateOldProgress(Context context) {
        SharedPreferences old = context.getSharedPreferences("screens.LuyenDocActivity", Context.MODE_PRIVATE);
        SharedPreferences.Editor oldEdit = old.edit();
        SharedPreferences.Editor next = prefs(context).edit();
        boolean changed = false;
        for (int i = 0; i < LESSON_COUNT; i++) {
            String oldKey = "reading_lessons" + i;
            if (old.getBoolean(oldKey, false)) {
                int lessonId = i + 1;
                if (prefs(context).getInt(key(context, lessonId, "score"), -1) < 0) {
                    next.putInt(key(context, lessonId, "score"), 0);
                    next.putBoolean(key(context, lessonId, "pending"), true);
                }
                oldEdit.remove(oldKey);
                changed = true;
            }
        }
        if (changed) {
            next.apply();
            oldEdit.apply();
        }
    }

    public static void sync(Activity activity, Callback callback) {
        if ("guest".equals(owner(activity))) {
            if (callback != null) callback.onComplete(false);
            return;
        }
        migrateOldProgress(activity);
        String account = owner(activity);
        JSONArray pending = new JSONArray();
        for (int i = 1; i <= LESSON_COUNT; i++) {
            if (!prefs(activity).getBoolean(account + "_" + i + "_pending", false)) continue;
            int score = prefs(activity).getInt(account + "_" + i + "_score", -1);
            if (score < 0) continue;
            JSONObject item = new JSONObject();
            try {
                item.put("lessonId", i);
                item.put("bestScore", score);
                pending.put(item);
            } catch (Exception error) {
                Log.w("ReadingProgress", "Could not prepare progress", error);
            }
        }
        JSONObject request = new JSONObject();
        try { request.put("progress", pending); }
        catch (Exception error) {
            if (callback != null) callback.onComplete(false);
            return;
        }
        AuthApi.authenticated(activity, "POST", "/api/reading/progress/sync", request,
                (status, body) -> {
                    if (status != 200 || !account.equals(owner(activity))) {
                        if (callback != null) callback.onComplete(false);
                        return;
                    }
                    JSONArray remote = body.optJSONArray("progress");
                    if (remote == null) {
                        if (callback != null) callback.onComplete(false);
                        return;
                    }
                    SharedPreferences.Editor editor = prefs(activity).edit();
                    for (int i = 0; i < remote.length(); i++) {
                        JSONObject row = remote.optJSONObject(i);
                        if (row == null) continue;
                        int lessonId = row.optInt("lessonId", -1);
                        int remoteScore = row.optInt("bestScore", -1);
                        if (lessonId < 1 || lessonId > LESSON_COUNT || remoteScore < 0 || remoteScore > 3)
                            continue;
                        int localScore = prefs(activity).getInt(account + "_" + lessonId + "_score", -1);
                        editor.putInt(account + "_" + lessonId + "_score", Math.max(localScore, remoteScore));
                        if (remoteScore >= localScore)
                            editor.putBoolean(account + "_" + lessonId + "_pending", false);
                    }
                    editor.apply();
                    if (callback != null) callback.onComplete(true);
                });
    }

    /** Tự gửi kết quả chưa đồng bộ khi người học quay lại ứng dụng. */
    public static void maybeAutoSync(Activity activity) {
        if ("guest".equals(owner(activity)) || autoBusy ||
                System.currentTimeMillis() - lastAutoAttempt < 60_000L) return;
        boolean pending = false;
        String account = owner(activity);
        for (int i = 1; i <= LESSON_COUNT; i++) {
            if (prefs(activity).getBoolean(account + "_" + i + "_pending", false)) {
                pending = true;
                break;
            }
        }
        if (!pending) return;
        autoBusy = true;
        lastAutoAttempt = System.currentTimeMillis();
        sync(activity, success -> autoBusy = false);
    }
}
