package com.example.language_app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local, JSON-backed storage for the user's deck list.
 * Decks are kept in SharedPreferences because the app is offline-first and
 * does not need a database yet. Ported from the shared GitHub project so decks
 * created/edited in the app survive restarts.
 */
object DeckStore {
    private const val PREFS = "deck_store"
    private const val KEY_DECKS = "decks"

    data class Deck(
        var id: String,
        var name: String,
        var description: String,
        var icon: String,
        var total: Int = 0,
        var due: Int = 0,
        var learning: Int = 0,
        var remembered: Int = 0,
        var mastered: Int = 0
    )

    fun load(context: Context): MutableList<Deck> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_DECKS, null)
        if (json == null) {
            val seeds = seedDecks()
            save(context, seeds)
            return seeds
        }

        return try {
            val array = JSONArray(json)
            val decks = mutableListOf<Deck>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                decks.add(
                    Deck(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        name = obj.optString("name", "Bộ thẻ"),
                        description = obj.optString("description", ""),
                        icon = obj.optString("icon", "cup"),
                        total = obj.optInt("total", 0),
                        due = obj.optInt("due", 0),
                        learning = obj.optInt("learning", 0),
                        remembered = obj.optInt("remembered", 0),
                        mastered = obj.optInt("mastered", 0)
                    )
                )
            }
            decks
        } catch (e: Exception) {
            val seeds = seedDecks()
            save(context, seeds)
            seeds
        }
    }

    fun save(context: Context, decks: List<Deck>) {
        val array = JSONArray()
        for (deck in decks) {
            val obj = JSONObject()
            try {
                obj.put("id", deck.id)
                obj.put("name", deck.name)
                obj.put("description", deck.description)
                obj.put("icon", deck.icon)
                obj.put("total", deck.total)
                obj.put("due", deck.due)
                obj.put("learning", deck.learning)
                obj.put("remembered", deck.remembered)
                obj.put("mastered", deck.mastered)
            } catch (e: Exception) {
                continue
            }
            array.put(obj)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DECKS, array.toString())
            .apply()
    }

    fun newDeck(name: String, description: String, icon: String): Deck =
        Deck(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            icon = icon
        )

    private fun seedDecks(): MutableList<Deck> = mutableListOf(
        Deck(
            "seed-everyday", "Everyday English",
            "Những từ và cụm từ thông dụng hằng ngày.", "cup",
            48, 12, 18, 12, 18
        ),
        Deck(
            "seed-travel", "Travel & explore",
            "Từ vựng cho du lịch, sân bay và những chuyến đi.", "compass",
            42, 8, 15, 11, 16
        ),
        Deck(
            "seed-work", "Work & ideas",
            "Từ vựng công việc, họp hành và ý tưởng.", "idea",
            36, 6, 9, 5, 22
        )
    )
}
