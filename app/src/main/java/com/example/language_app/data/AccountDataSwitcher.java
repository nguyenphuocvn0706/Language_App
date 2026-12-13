package com.example.language_app.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Keeps device-only study data separate when people share one installation. */
public final class AccountDataSwitcher {
    private static final String META = "account_data_switch";
    private static final String ACTIVE = "active_user";
    private static final String GUEST = "guest";
    private static final String[] STORES = {
            "deck_store", "card_store", "history_store", "deck_sync",
            "study_stats", "guest_study_progress", "profile_settings"
    };

    private AccountDataSwitcher() { }

    private static String activeUser(Context context) {
        String active = context.getSharedPreferences(META, Context.MODE_PRIVATE)
                .getString(ACTIVE, "");
        if (!active.isEmpty()) return active;
        String auth = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
                .getString("user_id", "");
        if (!auth.isEmpty()) return auth;
        String synced = context.getSharedPreferences("deck_sync", Context.MODE_PRIVATE)
                .getString("owner_id", "");
        return synced.isEmpty() ? GUEST : synced;
    }

    private static String backupName(String user, String store) {
        return "account_data_" + user + "_" + store;
    }

    private static boolean copy(Context context, String source, String target) {
        Map<String, ?> values = context.getSharedPreferences(source, Context.MODE_PRIVATE).getAll();
        SharedPreferences.Editor editor = context.getSharedPreferences(target, Context.MODE_PRIVATE)
                .edit().clear();
        for (Map.Entry<String, ?> entry : values.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value instanceof String) editor.putString(key, (String) value);
            else if (value instanceof Integer) editor.putInt(key, (Integer) value);
            else if (value instanceof Long) editor.putLong(key, (Long) value);
            else if (value instanceof Float) editor.putFloat(key, (Float) value);
            else if (value instanceof Boolean) editor.putBoolean(key, (Boolean) value);
            else if (value instanceof Set) {
                @SuppressWarnings("unchecked") Set<String> strings = (Set<String>) value;
                editor.putStringSet(key, new HashSet<>(strings));
            }
        }
        return editor.commit();
    }

    private static boolean save(Context context, String user) {
        for (String store : STORES) {
            if (!copy(context, store, backupName(user, store))) return false;
        }
        return true;
    }

    private static boolean restore(Context context, String user) {
        for (String store : STORES) {
            if (!copy(context, backupName(user, store), store)) return false;
        }
        return true;
    }

    private static boolean clear(Context context) {
        for (String store : STORES) {
            if (!context.getSharedPreferences(store, Context.MODE_PRIVATE).edit().clear().commit())
                return false;
        }
        return true;
    }

    public static boolean switchTo(Context context, String user) {
        if (user == null || user.isEmpty()) return false;
        String current = activeUser(context);
        if (current.equals(user)) return true;
        if (!save(context, current)) return false;
        SharedPreferences meta = context.getSharedPreferences(META, Context.MODE_PRIVATE);
        boolean returningUser = meta.getBoolean("saved_" + user, false);
        if (!GUEST.equals(current) || returningUser) {
            if (!clear(context)) return false;
            if (returningUser && !restore(context, user)) return false;
        }
        return meta.edit().putBoolean("saved_" + current, true)
                .putString(ACTIVE, user).commit();
    }

    public static boolean logout(Context context) {
        String current = activeUser(context);
        if (!GUEST.equals(current) && !save(context, current)) return false;
        if (!clear(context)) return false;
        return context.getSharedPreferences(META, Context.MODE_PRIVATE).edit()
                .putBoolean("saved_" + current, true).putString(ACTIVE, GUEST).commit();
    }
}
