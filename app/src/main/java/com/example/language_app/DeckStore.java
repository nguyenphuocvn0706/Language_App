package com.example.language_app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Local, JSON-backed storage for the user's deck list.
 * Decks are kept in SharedPreferences because the app is offline-first and
 * does not need a database yet. Ported from the shared GitHub project so decks
 * created/edited in the app survive restarts.
 */
public final class DeckStore {
    private static final String PREFS = "deck_store";
    private static final String KEY_DECKS = "decks";
    private static final String KEY_INITIAL_SEEDS_RESTORED = "initial_seeds_restored";

    private DeckStore() { }

    public static final class Deck {
        public String id;
        public String name;
        public String description;
        public String icon;
        public int total;
        public int due;
        public int learning;
        public int remembered;
        public int mastered;
        public long updatedAt;
        public long deletedAt;

        public Deck() { }

        public Deck(String id, String name, String description, String icon) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.icon = icon;
            this.updatedAt = System.currentTimeMillis();
        }

        public Deck(String id, String name, String description, String icon,
                    int total, int due, int learning, int remembered, int mastered) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.icon = icon;
            this.total = total;
            this.due = due;
            this.learning = learning;
            this.remembered = remembered;
            this.mastered = mastered;
        }
    }

    public static List<Deck> load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_DECKS, null);
        if (json == null) {
            List<Deck> seeds = seedDecks();
            save(context, seeds);
            prefs.edit().putBoolean(KEY_INITIAL_SEEDS_RESTORED, true).apply();
            return seeds;
        }

        try {
            JSONArray array = new JSONArray(json);
            List<Deck> decks = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                Deck deck = new Deck(
                        obj.optString("id", UUID.randomUUID().toString()),
                        obj.optString("name", "Bộ thẻ"),
                        obj.optString("description", ""),
                        obj.optString("icon", "cup"),
                        obj.optInt("total", 0),
                        obj.optInt("due", 0),
                        obj.optInt("learning", 0),
                        obj.optInt("remembered", 0),
                        obj.optInt("mastered", 0)
                );
                deck.updatedAt = obj.optLong("updated_at", 0L);
                deck.deletedAt = obj.optLong("deleted_at", 0L);
                if (deck.deletedAt != 0L) continue;
                decks.add(deck);
            }
            // Bản app trước có thể đã xóa các bộ mẫu; bổ sung lại đúng một lần.
            // Bộ tự tạo và bộ mẫu đã chỉnh sửa/đã chứa từ được giữ nguyên.
            if (!prefs.getBoolean(KEY_INITIAL_SEEDS_RESTORED, false)) {
                int position = 0;
                for (Deck seed : seedDecks()) {
                    if (!containsId(decks, seed.id)) decks.add(position, seed);
                    position++;
                }
                save(context, decks);
                prefs.edit().putBoolean(KEY_INITIAL_SEEDS_RESTORED, true).apply();
            }
            return decks;
        } catch (Exception error) {
            // Không ghi đè dữ liệu cũ nếu JSON bị lỗi.
            return new ArrayList<>();
        }
    }

    public static void save(Context context, List<Deck> decks) {
        Map<String, Deck> previous = readAll(context);
        long now = System.currentTimeMillis();
        Map<String, Deck> next = new LinkedHashMap<>();
        for (Deck deck : decks) {
            Deck before = previous.get(deck.id);
            if (before != null) {
                boolean changed = before.deletedAt != 0L
                        || !same(before.name, deck.name)
                        || !same(before.description, deck.description)
                        || !same(before.icon, deck.icon);
                deck.updatedAt = changed ? now : before.updatedAt;
            } else if (deck.updatedAt == 0L) {
                deck.updatedAt = now;
            }
            deck.deletedAt = 0L;
            next.put(deck.id, deck);
        }
        for (Deck old : previous.values()) {
            if (next.containsKey(old.id)) continue;
            if (old.deletedAt == 0L) {
                old.deletedAt = now;
                old.updatedAt = now;
            }
            next.put(old.id, old);
        }
        writeAll(context, next.values());
    }

    /** Bao gồm cả bộ thẻ đã xóa để máy khác nhận được thao tác xóa. */
    public static List<Deck> allForSync(Context context) {
        load(context);
        return new ArrayList<>(readAll(context).values());
    }

    public static void mergeFromSync(Context context, JSONArray remote) {
        Map<String, Deck> merged = readAll(context);
        for (int i = 0; i < remote.length(); i++) {
            JSONObject obj = remote.optJSONObject(i);
            if (obj == null) continue;
            String id = obj.optString("id", "");
            if (id.isEmpty()) continue;
            Deck incoming = new Deck(id, obj.optString("name", "Bộ thẻ"),
                    obj.optString("description", ""), obj.optString("icon", "cup"));
            incoming.updatedAt = obj.optLong("updatedAt", 0L);
            incoming.deletedAt = obj.optLong("deletedAt", 0L);
            Deck local = merged.get(id);
            if (local == null || local.updatedAt <= incoming.updatedAt) merged.put(id, incoming);
        }
        writeAll(context, merged.values());
    }

    private static Map<String, Deck> readAll(Context context) {
        Map<String, Deck> result = new LinkedHashMap<>();
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_DECKS, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                String id = obj.optString("id", "");
                if (id.isEmpty()) continue;
                Deck deck = new Deck(id, obj.optString("name", "Bộ thẻ"),
                        obj.optString("description", ""), obj.optString("icon", "cup"),
                        obj.optInt("total"), obj.optInt("due"), obj.optInt("learning"),
                        obj.optInt("remembered"), obj.optInt("mastered"));
                deck.updatedAt = obj.optLong("updated_at", 0L);
                deck.deletedAt = obj.optLong("deleted_at", 0L);
                result.put(id, deck);
            }
        } catch (Exception ignored) { }
        return result;
    }

    private static void writeAll(Context context, java.util.Collection<Deck> decks) {
        JSONArray array = new JSONArray();
        for (Deck deck : decks) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", deck.id);
                obj.put("name", deck.name);
                obj.put("description", deck.description);
                obj.put("icon", deck.icon);
                obj.put("total", deck.total);
                obj.put("due", deck.due);
                obj.put("learning", deck.learning);
                obj.put("remembered", deck.remembered);
                obj.put("mastered", deck.mastered);
                obj.put("updated_at", deck.updatedAt);
                obj.put("deleted_at", deck.deletedAt);
            } catch (Exception ignored) {
                continue;
            }
            array.put(obj);
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DECKS, array.toString())
                .apply();
    }

    private static boolean same(String first, String second) {
        return first == null ? second == null : first.equals(second);
    }

    public static Deck newDeck(String name, String description, String icon) {
        return new Deck(UUID.randomUUID().toString(), name, description, icon);
    }

    private static boolean containsId(List<Deck> decks, String id) {
        for (Deck deck : decks) {
            if (id.equals(deck.id)) return true;
        }
        return false;
    }

    private static List<Deck> seedDecks() {
        List<Deck> decks = new ArrayList<>();
        decks.add(new Deck("seed-everyday", "Everyday English",
                "Những từ và cụm từ thông dụng hằng ngày.", "cup"));
        decks.add(new Deck("seed-travel", "Travel & explore",
                "Từ vựng cho du lịch, sân bay và những chuyến đi.", "compass"));
        decks.add(new Deck("seed-work", "Work & ideas",
                "Từ vựng công việc, họp hành và ý tưởng.", "idea"));
        for (Deck deck : decks) deck.updatedAt = 1L;
        return decks;
    }
}
