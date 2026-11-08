package com.example.language_app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Local, JSON-backed storage for the user's deck list.
 * Decks are kept in SharedPreferences because the app is offline-first and
 * does not need a database yet.
 */
final class DeckStore {

    private static final String PREFS = "deck_store";
    private static final String KEY_DECKS = "decks";

    static final class Deck {
        String id;
        String name;
        String description;
        String icon;
        int total;
        int due;
        int learning;
        int remembered;
        int mastered;
    }

    private DeckStore() {
    }

    static List<Deck> load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_DECKS, null);
        if (json == null) {
            List<Deck> seeds = seedDecks();
            save(context, seeds);
            return seeds;
        }

        try {
            JSONArray array = new JSONArray(json);
            List<Deck> decks = new ArrayList<>(array.length());
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) continue;
                Deck deck = new Deck();
                deck.id = object.optString("id", UUID.randomUUID().toString());
                deck.name = object.optString("name", "Bộ thẻ");
                deck.description = object.optString("description", "");
                deck.icon = object.optString("icon", "cup");
                deck.total = object.optInt("total", 0);
                deck.due = object.optInt("due", 0);
                deck.learning = object.optInt("learning", 0);
                deck.remembered = object.optInt("remembered", 0);
                deck.mastered = object.optInt("mastered", 0);
                decks.add(deck);
            }
            return decks;
        } catch (JSONException ignored) {
            List<Deck> seeds = seedDecks();
            save(context, seeds);
            return seeds;
        }
    }

    static void save(Context context, List<Deck> decks) {
        JSONArray array = new JSONArray();
        for (Deck deck : decks) {
            JSONObject object = new JSONObject();
            try {
                object.put("id", deck.id);
                object.put("name", deck.name);
                object.put("description", deck.description);
                object.put("icon", deck.icon);
                object.put("total", deck.total);
                object.put("due", deck.due);
                object.put("learning", deck.learning);
                object.put("remembered", deck.remembered);
                object.put("mastered", deck.mastered);
            } catch (JSONException ignored) {
                continue;
            }
            array.put(object);
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DECKS, array.toString())
                .apply();
    }

    static Deck newDeck(String name, String description, String icon) {
        Deck deck = new Deck();
        deck.id = UUID.randomUUID().toString();
        deck.name = name;
        deck.description = description;
        deck.icon = icon;
        return deck;
    }

    private static List<Deck> seedDecks() {
        List<Deck> decks = new ArrayList<>(3);
        decks.add(seed("seed-everyday", "Everyday English",
                "Những từ và cụm từ thông dụng hằng ngày.", "cup",
                48, 12, 18, 12, 18));
        decks.add(seed("seed-travel", "Travel & explore",
                "Từ vựng cho du lịch, sân bay và những chuyến đi.", "compass",
                42, 8, 15, 11, 16));
        decks.add(seed("seed-work", "Work & ideas",
                "Từ vựng công việc, họp hành và ý tưởng.", "idea",
                36, 6, 9, 5, 22));
        return decks;
    }

    private static Deck seed(String id, String name, String description, String icon,
                             int total, int due, int learning, int remembered, int mastered) {
        Deck deck = new Deck();
        deck.id = id;
        deck.name = name;
        deck.description = description;
        deck.icon = icon;
        deck.total = total;
        deck.due = due;
        deck.learning = learning;
        deck.remembered = remembered;
        deck.mastered = mastered;
        return deck;
    }
}
