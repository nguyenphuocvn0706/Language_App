package com.example.language_app.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

        List<HistoryEntry> entries = readAll(context);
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
        entry.deletedAt = 0L;
        entries.add(0, entry);
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
        write(context, entries);
    }

    /** Toàn bộ lịch sử, mới nhất trước. */
    public static List<HistoryEntry> load(Context context) {
        List<HistoryEntry> active = readAll(context);
        active.removeIf(entry -> entry.deletedAt != 0L);
        return active;
    }

    /** Bao gồm các mục đã xóa để thao tác xóa được đồng bộ. */
    public static List<HistoryEntry> allForSync(Context context) {
        return readAll(context);
    }

    private static List<HistoryEntry> readAll(Context context) {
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
                entry.deletedAt = obj.optLong("deleted_at", 0L);
                if (!entry.title.isEmpty()) {
                    entries.add(entry);
                }
            }
        } catch (Exception error) {
            Log.w(TAG, "Dữ liệu lịch sử bị hỏng, bắt đầu lại", error);
        }
        entries.sort((left, right) -> Long.compare(
                Math.max(right.createdAt, right.deletedAt),
                Math.max(left.createdAt, left.deletedAt)));
        return entries;
    }

    public static void clear(Context context) {
        List<HistoryEntry> entries = readAll(context);
        long now = System.currentTimeMillis();
        for (HistoryEntry entry : entries) if (entry.deletedAt == 0L) entry.deletedAt = now;
        write(context, entries);
    }

    public static void delete(Context context, String id) {
        if (id == null || id.isEmpty()) {
            return;
        }
        List<HistoryEntry> entries = readAll(context);
        for (HistoryEntry entry : entries) {
            if (id.equals(entry.id)) entry.deletedAt = System.currentTimeMillis();
        }
        write(context, entries);
    }

    public static void mergeFromSync(Context context, JSONArray remote) {
        List<HistoryEntry> merged = readAll(context);
        for (int i = 0; i < remote.length(); i++) {
            JSONObject obj = remote.optJSONObject(i);
            if (obj == null) continue;
            String id = obj.optString("id", "");
            if (id.isEmpty()) continue;
            HistoryEntry incoming = new HistoryEntry();
            incoming.id = id;
            incoming.type = obj.optString("type", HistoryEntry.TYPE_WORD);
            incoming.title = obj.optString("title", "");
            incoming.subtitle = obj.optString("subtitle", "");
            incoming.detail = obj.optString("detail", "");
            incoming.context = obj.optString("context", "");
            incoming.translation = obj.optString("translation", "");
            incoming.createdAt = obj.optLong("createdAt", 0L);
            incoming.deletedAt = obj.optLong("deletedAt", 0L);
            int position = -1;
            for (int j = 0; j < merged.size(); j++) {
                if (id.equals(merged.get(j).id)) { position = j; break; }
            }
            if (position < 0) merged.add(incoming);
            else {
                HistoryEntry local = merged.get(position);
                if (Math.max(incoming.createdAt, incoming.deletedAt)
                        >= Math.max(local.createdAt, local.deletedAt)) merged.set(position, incoming);
            }
        }
        merged.sort((a, b) -> Long.compare(Math.max(b.createdAt, b.deletedAt),
                Math.max(a.createdAt, a.deletedAt)));
        if (merged.size() > MAX_ENTRIES) merged = new ArrayList<>(merged.subList(0, MAX_ENTRIES));
        write(context, merged);
    }

    /** Hàm thuần Java: chèn mục mới lên đầu, xoá bản trùng cùng loại+nội dung, giới hạn số lượng. */
    public static List<HistoryEntry> prependAndDeduplicate(List<HistoryEntry> existing,
                                                           HistoryEntry entry,
                                                           int maxItems) {
        List<HistoryEntry> result = new ArrayList<>();
        if (entry != null) {
            result.add(entry);
        }
        String newKey = entry == null ? "" : entry.dedupeKey();
        if (existing != null) {
            for (HistoryEntry item : existing) {
                if (item == null) continue;
                if (!newKey.isEmpty() && newKey.equals(item.dedupeKey())) continue;
                result.add(item);
                if (result.size() >= maxItems) break;
            }
        }
        return result;
    }

    /** Hàm thuần Java: lọc danh sách theo loại ({@code null} = tất cả) và từ khoá tìm kiếm. */
    public static List<HistoryEntry> filter(List<HistoryEntry> all, String typeFilter, String query) {
        List<HistoryEntry> result = new ArrayList<>();
        if (all == null) return result;
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (HistoryEntry item : all) {
            if (item == null) continue;
            if (typeFilter != null && !typeFilter.isEmpty() && !typeFilter.equals(item.type)) {
                continue;
            }
            if (!needle.isEmpty() && !matchesQuery(item, needle)) {
                continue;
            }
            result.add(item);
        }
        return result;
    }

    private static boolean matchesQuery(HistoryEntry item, String needle) {
        return containsIgnoreCase(item.title, needle)
                || containsIgnoreCase(item.subtitle, needle)
                || containsIgnoreCase(item.detail, needle)
                || containsIgnoreCase(item.context, needle)
                || containsIgnoreCase(item.translation, needle)
                || containsIgnoreCase(item.sourceText, needle)
                || containsIgnoreCase(item.translatedText, needle);
    }

    private static boolean containsIgnoreCase(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(needle);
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
                obj.put("deleted_at", entry.deletedAt);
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
