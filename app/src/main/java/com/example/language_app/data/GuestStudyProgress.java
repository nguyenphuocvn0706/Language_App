package com.example.language_app.data;

import android.content.Context;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Tiến độ ôn thẻ của khách, chỉ lưu trên thiết bị. */
public final class GuestStudyProgress {
    private static final String PREFS = "guest_study_progress";
    private static final TimeZone ZONE = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private GuestStudyProgress() { }

    public static final class Summary {
        public int savedWords;
        public int masteredWords;
        public int todaySeconds;
        public int weekSeconds;
        public int streakDays;
    }

    public static void record(Context context, String deckId, String word,
                              String rating, int durationSeconds) {
        JSONObject ratings = read(context, "ratings");
        String key = deckId + "|" + word.trim().toLowerCase(Locale.ROOT);
        try {
            ratings.put(key, rating);
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("ratings", ratings.toString()).apply();
        } catch (Exception ignored) { }
    }

    public static void recordOnlineSeconds(Context context, int seconds) {
        JSONObject days = read(context, "days");
        String today = dayKey(Calendar.getInstance(ZONE));
        try {
            days.put(today, days.optInt(today) + seconds);
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("days", days.toString()).apply();
        } catch (Exception ignored) { }
    }

    public static Summary summary(Context context) {
        Summary result = new Summary();
        List<SavedWord> cards = new LocalCardRepository(context).activeCards(null);
        result.savedWords = cards.size();
        JSONObject ratings = read(context, "ratings");
        for (SavedWord card : cards) {
            if ("mastered".equals(ratings.optString(card.deckId + "|" +
                    card.word.trim().toLowerCase(Locale.ROOT)))) result.masteredWords++;
        }
        JSONObject days = read(context, "days");
        Calendar calendar = Calendar.getInstance(ZONE);
        String today = dayKey(calendar);
        result.todaySeconds = days.optInt(today);
        Calendar weekStart = (Calendar) calendar.clone();
        int weekday = weekStart.get(Calendar.DAY_OF_WEEK);
        weekStart.add(Calendar.DAY_OF_MONTH, -((weekday + 5) % 7));
        for (int i = 0; i < 7; i++) {
            Calendar day = (Calendar) weekStart.clone();
            day.add(Calendar.DAY_OF_MONTH, i);
            result.weekSeconds += days.optInt(dayKey(day));
        }
        if (days.optInt(today) == 0) calendar.add(Calendar.DAY_OF_MONTH, -1);
        while (days.optInt(dayKey(calendar)) > 0 && result.streakDays < 366) {
            result.streakDays++;
            calendar.add(Calendar.DAY_OF_MONTH, -1);
        }
        return result;
    }

    private static JSONObject read(Context context, String key) {
        try {
            return new JSONObject(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(key, "{}"));
        } catch (Exception ignored) {
            return new JSONObject();
        }
    }

    private static String dayKey(Calendar calendar) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setTimeZone(ZONE);
        return format.format(new Date(calendar.getTimeInMillis()));
    }
}
