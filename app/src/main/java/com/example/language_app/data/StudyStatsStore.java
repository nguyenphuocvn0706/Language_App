package com.example.language_app.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * Lưu thời gian học hằng ngày (tính bằng giây), mục tiêu phút/ngày và chuỗi ngày học (streak)
 * trên thiết bị để hiển thị dữ liệu thật ở màn hình Trang chủ.
 */
public final class StudyStatsStore {

    private static final String PREFS = "study_stats";
    private static final String KEY_DAILY_SECONDS = "daily_seconds";
    private static final String KEY_GOAL_MINUTES = "goal_minutes";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MINUTE = "reminder_minute";
    private static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    public static final int DEFAULT_GOAL_MINUTES = 15;

    private StudyStatsStore() {
    }

    /** Ghi nhận thêm thời gian học (giây) vào ngày hôm nay. */
    public static void addStudySeconds(Context context, int seconds) {
        if (context == null || seconds <= 0) return;
        String today = dayKey(System.currentTimeMillis());
        Map<String, Integer> map = loadDailySeconds(context);
        int current = map.containsKey(today) ? map.get(today) : 0;
        map.put(today, current + seconds);
        saveDailySeconds(context, map);
    }

    public static int todayMinutes(Context context) {
        int sec = todaySeconds(context);
        if (sec <= 0) return 0;
        return Math.max(1, Math.round(sec / 60f));
    }

    public static int todaySeconds(Context context) {
        Map<String, Integer> map = loadDailySeconds(context);
        Integer sec = map.get(dayKey(System.currentTimeMillis()));
        return sec == null ? 0 : sec;
    }

    public static int goalMinutes(Context context) {
        return Math.max(5, prefs(context).getInt(KEY_GOAL_MINUTES, DEFAULT_GOAL_MINUTES));
    }

    public static void setGoalMinutes(Context context, int minutes) {
        prefs(context).edit()
                .putInt(KEY_GOAL_MINUTES, Math.max(5, Math.min(120, minutes)))
                .apply();
    }

    public static boolean reminderEnabled(Context context) {
        return prefs(context).getBoolean(KEY_REMINDER_ENABLED, false);
    }

    public static int reminderHour(Context context) {
        return prefs(context).getInt(KEY_REMINDER_HOUR, 20);
    }

    public static int reminderMinute(Context context) {
        return prefs(context).getInt(KEY_REMINDER_MINUTE, 0);
    }

    public static void setReminder(Context context, boolean enabled, int hour, int minute) {
        prefs(context).edit()
                .putBoolean(KEY_REMINDER_ENABLED, enabled)
                .putInt(KEY_REMINDER_HOUR, Math.max(0, Math.min(23, hour)))
                .putInt(KEY_REMINDER_MINUTE, Math.max(0, Math.min(59, minute)))
                .apply();
    }

    public static int currentStreakDays(Context context) {
        return computeStreakDays(loadDailySeconds(context), System.currentTimeMillis());
    }

    /** Thuật toán thuần Java tính số ngày học liên tiếp tới hôm nay (hoặc hôm qua). */
    public static int computeStreakDays(Map<String, Integer> dailySeconds, long nowMs) {
        if (dailySeconds == null || dailySeconds.isEmpty()) return 0;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMs);

        // Nếu hôm nay chưa học thì vẫn giữ streak tính đến hết hôm qua.
        if (secondsFor(dailySeconds, cal) <= 0) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
            if (secondsFor(dailySeconds, cal) <= 0) {
                return 0;
            }
        }

        int streak = 0;
        while (secondsFor(dailySeconds, cal) > 0 && streak < 3650) {
            streak++;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return streak;
    }

    private static int secondsFor(Map<String, Integer> map, Calendar cal) {
        Integer value = map.get(dayKey(cal.getTimeInMillis()));
        return value == null ? 0 : value;
    }

    public static String dayKey(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(millis));
    }

    private static Map<String, Integer> loadDailySeconds(Context context) {
        Map<String, Integer> map = new HashMap<>();
        String json = prefs(context).getString(KEY_DAILY_SECONDS, null);
        if (json == null || json.isEmpty()) return map;
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                int v = obj.optInt(k, 0);
                if (v > 0) map.put(k, v);
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private static void saveDailySeconds(Context context, Map<String, Integer> map) {
        JSONObject obj = new JSONObject();
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            try {
                obj.put(entry.getKey(), entry.getValue());
            } catch (Exception ignored) {
            }
        }
        prefs(context).edit().putString(KEY_DAILY_SECONDS, obj.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
