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
 * Lưu lịch sử tra từ, quét văn bản và nhận diện đồ vật trong {@link SharedPreferences}
 * dưới dạng JSON (giới hạn 200 mục gần nhất, tự gộp bản ghi trùng lặp).
 */
public final class HistoryStore {

    private static final String TAG = "HistoryStore";
    private static final String PREFS = "lookup_history_store";
    private static final String KEY_ITEMS = "items";
    public static final int MAX_ITEMS = 200;

    private HistoryStore() {
    }

    public static void recordWord(Context context, String word, String phonetic, String meaningVi,
                                  String definitionEn, String exampleEn, String exampleVi,
                                  String sourceLabel) {
        if (context == null || word == null || word.trim().isEmpty()) return;
        HistoryEntry entry = new HistoryEntry(
                UUID.randomUUID().toString(),
                HistoryEntry.TYPE_WORD,
                word.trim(),
                meaningVi,
                word.trim(),
                meaningVi,
                phonetic,
                definitionEn,
                exampleEn,
                exampleVi,
                sourceLabel == null ? "Tra từ" : sourceLabel,
                System.currentTimeMillis());
        add(context, entry);
    }

    public static void recordTextScan(Context context, String sourceText, String translatedText,
                                      String sourceLabel) {
        if (context == null || sourceText == null || sourceText.trim().isEmpty()) return;
        String cleanSource = sourceText.trim().replaceAll("\\s+", " ");
        String previewTitle = cleanSource.length() > 72
                ? cleanSource.substring(0, 72) + "…" : cleanSource;
        String cleanTrans = translatedText == null ? "" : translatedText.trim().replaceAll("\\s+", " ");
        String previewSub = cleanTrans.length() > 90
                ? cleanTrans.substring(0, 90) + "…" : cleanTrans;

        HistoryEntry entry = new HistoryEntry(
                UUID.randomUUID().toString(),
                HistoryEntry.TYPE_TEXT,
                previewTitle,
                previewSub,
                sourceText.trim(),
                translatedText == null ? "" : translatedText.trim(),
                "",
                "",
                "",
                "",
                sourceLabel == null ? "Quét văn bản" : sourceLabel,
                System.currentTimeMillis());
        add(context, entry);
    }

    public static void recordObjectScan(Context context, String primaryWord, String phonetic,
                                        String meaningVi, String definitionEn, String exampleEn,
                                        String allObjectsSummary) {
        if (context == null || primaryWord == null || primaryWord.trim().isEmpty()) return;
        HistoryEntry entry = new HistoryEntry(
                UUID.randomUUID().toString(),
                HistoryEntry.TYPE_OBJECT,
                primaryWord.trim(),
                allObjectsSummary == null || allObjectsSummary.trim().isEmpty()
                        ? meaningVi : allObjectsSummary.trim(),
                primaryWord.trim(),
                meaningVi,
                phonetic,
                definitionEn,
                exampleEn,
                "",
                "Nhận diện đồ vật",
                System.currentTimeMillis());
        add(context, entry);
    }

    public static void add(Context context, HistoryEntry entry) {
        if (context == null || entry == null || entry.title == null || entry.title.isEmpty()) return;
        List<HistoryEntry> updated = prependAndDeduplicate(load(context), entry, MAX_ITEMS);
        save(context, updated);
    }

    public static void delete(Context context, String id) {
        if (context == null || id == null || id.isEmpty()) return;
        List<HistoryEntry> items = load(context);
        List<HistoryEntry> kept = new ArrayList<>();
        for (HistoryEntry item : items) {
            if (!id.equals(item.id)) kept.add(item);
        }
        save(context, kept);
    }

    public static void clear(Context context) {
        if (context == null) return;
        prefs(context).edit().remove(KEY_ITEMS).apply();
    }

    public static List<HistoryEntry> load(Context context) {
        List<HistoryEntry> result = new ArrayList<>();
        if (context == null) return result;
        String json = prefs(context).getString(KEY_ITEMS, null);
        if (json == null || json.isEmpty()) return result;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                result.add(new HistoryEntry(
                        obj.optString("id", UUID.randomUUID().toString()),
                        obj.optString("type", HistoryEntry.TYPE_WORD),
                        obj.optString("title", ""),
                        obj.optString("subtitle", ""),
                        obj.optString("source_text", ""),
                        obj.optString("translated_text", ""),
                        obj.optString("phonetic", ""),
                        obj.optString("definition_en", ""),
                        obj.optString("example_en", ""),
                        obj.optString("example_vi", ""),
                        obj.optString("source_label", ""),
                        obj.optLong("timestamp", 0L)
                ));
            }
        } catch (Exception error) {
            Log.w(TAG, "Không đọc được lịch sử tra cứu", error);
        }
        return result;
    }

    /** Hàm thuần Java: chèn mục mới lên đầu, xoá bản trùng cùng loại+tiêu đề, giới hạn số lượng. */
    public static List<HistoryEntry> prependAndDeduplicate(List<HistoryEntry> existing,
                                                           HistoryEntry entry,
                                                           int maxItems) {
        List<HistoryEntry> result = new ArrayList<>();
        if (entry != null) {
            result.add(entry);
        }
        String newKey = dedupKey(entry);
        if (existing != null) {
            for (HistoryEntry item : existing) {
                if (item == null) continue;
                if (!newKey.isEmpty() && newKey.equals(dedupKey(item))) continue;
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
                || containsIgnoreCase(item.sourceText, needle)
                || containsIgnoreCase(item.translatedText, needle);
    }

    private static boolean containsIgnoreCase(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String dedupKey(HistoryEntry entry) {
        if (entry == null || entry.title == null) return "";
        String type = entry.type == null ? "" : entry.type;
        String text = entry.sourceText != null && !entry.sourceText.isEmpty()
                ? entry.sourceText : entry.title;
        return type + "::" + text.trim().toLowerCase(Locale.ROOT);
    }

    private static void save(Context context, List<HistoryEntry> items) {
        JSONArray array = new JSONArray();
        for (HistoryEntry item : items) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", item.id);
                obj.put("type", item.type);
                obj.put("title", item.title);
                obj.put("subtitle", item.subtitle);
                obj.put("source_text", item.sourceText);
                obj.put("translated_text", item.translatedText);
                obj.put("phonetic", item.phonetic);
                obj.put("definition_en", item.definitionEn);
                obj.put("example_en", item.exampleEn);
                obj.put("example_vi", item.exampleVi);
                obj.put("source_label", item.sourceLabel);
                obj.put("timestamp", item.timestamp);
                array.put(obj);
            } catch (Exception ignored) {
            }
        }
        prefs(context).edit().putString(KEY_ITEMS, array.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
