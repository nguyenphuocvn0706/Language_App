package com.example.language_app.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Lưu lịch sử tra cứu trong SharedPreferences dưới dạng JSON.
 *
 * <p>Cùng cách lưu với {@link LocalCardRepository} và {@code DeckStore}: không cần
 * Room hay migration, dữ liệu nằm trên thiết bị và sẵn sàng để đồng bộ sau này.
 * Mỗi lần tra được chèn lên đầu; bản ghi trùng (cùng loại + nội dung + ngữ cảnh)
 * được cập nhật thay vì nhân đôi, và danh sách bị giới hạn để không phình vô hạn.
 */
public final class HistoryStore {

    private static final String TAG = "HistoryStore";
    private static final String PREFS = "history_store";
    private static final String KEY_ENTRIES = "entries";
    private static final int MAX_ENTRIES = 200;

    private HistoryStore() {
    }

    /** Ghi một lượt tra; giữ lịch sử mới nhất trước và chống trùng. */
    public static void record(Context context, HistoryEntry entry) {
        if (entry == null) {
            return;
        }
        String title = entry.title == null ? "" : entry.title.trim();
        if (title.isEmpty()) {
            return;
        }
        entry.title = title;

        List<HistoryEntry> entries = load(context);
        String key = entry.dedupeKey();
        HistoryEntry existing = null;
        for (HistoryEntry candidate : entries) {
            if (candidate.dedupeKey().equals(key)) {
                existing = candidate;
                break;
            }
        }
        if (existing != null) {
            entries.remove(existing);
            entry.id = existing.id;
        } else {
            entry.id = UUID.randomUUID().toString();
        }
        entry.createdAt = System.currentTimeMillis();
        entries.add(0, entry);
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
        write(context, entries);
    }

    /** Toàn bộ lịch sử, mới nhất trước. */
    public static List<HistoryEntry> load(Context context) {
        String json = prefs(context).getString(KEY_ENTRIES, null);
        List<HistoryEntry> entries = new ArrayList<>();
        if (json == null) {
            return entries;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                HistoryEntry entry = new HistoryEntry();
                entry.id = obj.optString("id", UUID.randomUUID().toString());
                entry.type = obj.optString("type", HistoryEntry.TYPE_WORD);
                entry.title = obj.optString("title", "");
                entry.subtitle = obj.optString("subtitle", "");
                entry.detail = obj.optString("detail", "");
                entry.context = obj.optString("context", "");
                entry.translation = obj.optString("translation", "");
                entry.createdAt = obj.optLong("created_at", 0L);
                if (!entry.title.isEmpty()) {
                    entries.add(entry);
                }
            }
        } catch (Exception error) {
            Log.w(TAG, "Dữ liệu lịch sử bị hỏng, bắt đầu lại", error);
        }
        entries.sort((left, right) -> Long.compare(right.createdAt, left.createdAt));
        return entries;
    }

    public static void clear(Context context) {
        prefs(context).edit().remove(KEY_ENTRIES).apply();
    }

    public static void delete(Context context, String id) {
        if (id == null || id.isEmpty()) {
            return;
        }
        List<HistoryEntry> entries = load(context);
        entries.removeIf(entry -> id.equals(entry.id));
        write(context, entries);
    }

    private static void write(Context context, List<HistoryEntry> entries) {
        JSONArray array = new JSONArray();
        for (HistoryEntry entry : entries) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", entry.id);
                obj.put("type", entry.type);
                obj.put("title", entry.title);
                obj.put("subtitle", entry.subtitle);
                obj.put("detail", entry.detail);
                obj.put("context", entry.context);
                obj.put("translation", entry.translation);
                obj.put("created_at", entry.createdAt);
            } catch (Exception ignored) {
                continue;
            }
            array.put(obj);
        }
        prefs(context).edit().putString(KEY_ENTRIES, array.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
