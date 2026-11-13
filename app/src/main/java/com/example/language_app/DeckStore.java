package com.example.language_app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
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

        public Deck() { }

        public Deck(String id, String name, String description, String icon) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.icon = icon;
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
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_DECKS, null);
        if (json == null) {
            List<Deck> seeds = seedDecks();
            save(context, seeds);
            return seeds;
        }

        try {
            JSONArray array = new JSONArray(json);
            List<Deck> decks = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                decks.add(new Deck(
                        obj.optString("id", UUID.randomUUID().toString()),
                        obj.optString("name", "Bộ thẻ"),
                        obj.optString("description", ""),
                        obj.optString("icon", "cup"),
                        obj.optInt("total", 0),
                        obj.optInt("due", 0),
                        obj.optInt("learning", 0),
                        obj.optInt("remembered", 0),
                        obj.optInt("mastered", 0)
                ));
            }
            return decks;
        } catch (Exception error) {
            List<Deck> seeds = seedDecks();
            save(context, seeds);
            return seeds;
        }
    }

    public static void save(Context context, List<Deck> decks) {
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

    public static Deck newDeck(String name, String description, String icon) {
        return new Deck(UUID.randomUUID().toString(), name, description, icon);
    }

    private static List<Deck> seedDecks() {
        List<Deck> decks = new ArrayList<>();
        decks.add(new Deck(
                "seed-everyday", "Everyday English",
                "Những từ và cụm từ thông dụng hằng ngày.", "cup",
                48, 12, 18, 12, 18));
        decks.add(new Deck(
                "seed-travel", "Travel & explore",
                "Từ vựng cho du lịch, sân bay và những chuyến đi.", "compass",
                42, 8, 15, 11, 16));
        decks.add(new Deck(
                "seed-work", "Work & ideas",
                "Từ vựng công việc, họp hành và ý tưởng.", "idea",
                36, 6, 9, 5, 22));
        return decks;
    }
}
