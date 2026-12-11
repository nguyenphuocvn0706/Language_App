package com.example.language_app.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Lưu từ vựng trong SharedPreferences dưới dạng JSON.
 *
 * <p>Cách lưu giống {@code DeckStore} để app vẫn chạy offline, không cần Room hay
 * migration database. Mỗi bản ghi có id do thiết bị sinh và mốc thời gian để sau này
 * đồng bộ với máy chủ.
 */
public final class LocalCardRepository implements CardRepository {

    private static final String TAG = "LocalCardRepository";
    private static final String PREFS = "card_store";
    private static final String KEY_CARDS = "cards";

    private final Context context;

    public LocalCardRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public void save(SavedWord card, Callback callback) {
        if (card == null || card.word == null || card.word.trim().isEmpty()) {
            callback.onError(new IllegalArgumentException("Thẻ từ chưa có nội dung."));
            return;
        }
        try {
            List<SavedWord> cards = read();
            long now = System.currentTimeMillis();

            SavedWord existing = findActive(cards, card.deckId, card.word);
            SavedWord stored;
            if (existing != null) {
                existing.phonetic = card.phonetic;
                existing.meaningVi = card.meaningVi;
                existing.definitionEn = card.definitionEn;
                existing.exampleEn = card.exampleEn;
                existing.sentence = card.sentence;
                existing.updatedAt = now;
                stored = existing;
            } else {
                card.id = UUID.randomUUID().toString();
                card.createdAt = now;
                card.updatedAt = now;
                card.deletedAt = 0L;
                cards.add(card);
                stored = card;
            }

            write(cards);
            callback.onSaved(stored);
        } catch (Exception error) {
            Log.w(TAG, "Không lưu được thẻ từ", error);
            callback.onError(error);
        }
    }

    @Override
    public void delete(String id, Callback callback) {
        if (id == null || id.isEmpty()) {
            callback.onError(new IllegalArgumentException("Thẻ từ không hợp lệ."));
            return;
        }
        try {
            List<SavedWord> cards = read();
            long now = System.currentTimeMillis();
            for (SavedWord card : cards) {
                if (id.equals(card.id)) {
                    card.deletedAt = now;
                    card.updatedAt = now;
                    write(cards);
                    callback.onSaved(card);
                    return;
                }
            }
            callback.onError(new IllegalStateException("Không tìm thấy thẻ từ."));
        } catch (Exception error) {
            callback.onError(error);
        }
    }

    @Override
    public List<SavedWord> activeCards(String deckId) {
        List<SavedWord> result = new ArrayList<>();
        for (SavedWord card : read()) {
            if (card.deletedAt != 0L) {
                continue;
            }
            if (deckId != null && !deckId.equals(card.deckId)) {
                continue;
            }
            result.add(card);
        }
        // Mới lưu trước, để bộ thẻ và phiên ôn tập bắt đầu từ từ gần nhất.
        result.sort((left, right) -> Long.compare(right.createdAt, left.createdAt));
        return result;
    }

    @Override
    public boolean contains(String deckId, String word) {
        return findActive(read(), deckId, word) != null;
    }

    /** Bao gồm bản ghi đã xóa để truyền thao tác xóa sang máy khác. */
    public List<SavedWord> allForSync() {
        return read();
    }

    /** Máy chủ là kết quả hợp nhất; giữ bản trên máy nếu mới hơn phản hồi. */
    public void mergeFromSync(JSONArray remote) {
        Map<String, SavedWord> merged = new LinkedHashMap<>();
        for (SavedWord card : read()) {
            String key = syncKey(card.deckId, card.word);
            SavedWord previous = merged.get(key);
            if (previous == null || previous.updatedAt <= card.updatedAt) merged.put(key, card);
        }
        for (int i = 0; i < remote.length(); i++) {
            JSONObject obj = remote.optJSONObject(i);
            if (obj == null) continue;
            String deckId = obj.optString("deckId", "");
            String word = obj.optString("word", "");
            if (deckId.isEmpty() || word.isEmpty()) continue;
            String key = syncKey(deckId, word);
            SavedWord local = merged.get(key);
            long updatedAt = obj.optLong("updatedAt", 0L);
            if (local != null && local.updatedAt > updatedAt) continue;
            SavedWord incoming = new SavedWord(word);
            incoming.id = local == null ? obj.optString("id", UUID.randomUUID().toString()) : local.id;
            incoming.deckId = deckId;
            incoming.phonetic = obj.optString("phonetic", "");
            incoming.meaningVi = obj.optString("meaningVi", "");
            incoming.definitionEn = obj.optString("definitionEn", "");
            incoming.exampleEn = obj.optString("exampleEn", "");
            incoming.sentence = obj.optString("sentence", "");
            incoming.createdAt = local == null ? obj.optLong("createdAt", updatedAt) : local.createdAt;
            incoming.updatedAt = updatedAt;
            incoming.deletedAt = obj.optLong("deletedAt", 0L);
            merged.put(key, incoming);
        }
        write(new ArrayList<>(merged.values()));
    }

    public void markDeckDeleted(String deckId, long deletedAt) {
        List<SavedWord> cards = read();
        boolean changed = false;
        for (SavedWord card : cards) {
            if (deckId.equals(card.deckId) && card.deletedAt == 0L) {
                card.deletedAt = deletedAt;
                card.updatedAt = Math.max(card.updatedAt, deletedAt);
                changed = true;
            }
        }
        if (changed) write(cards);
    }

    private static String syncKey(String deckId, String word) {
        return (deckId == null ? "" : deckId) + "\u0000" + normalize(word);
    }

    private static SavedWord findActive(List<SavedWord> cards, String deckId, String word) {
        String key = normalize(word);
        for (SavedWord card : cards) {
            if (card.deletedAt != 0L) {
                continue;
            }
            if (deckId != null && !deckId.equals(card.deckId)) {
                continue;
            }
            if (normalize(card.word).equals(key)) {
                return card;
            }
        }
        return null;
    }

    private static String normalize(String word) {
        return word == null ? "" : word.trim().toLowerCase(Locale.ROOT);
    }

    private List<SavedWord> read() {
        String json = prefs().getString(KEY_CARDS, null);
        List<SavedWord> cards = new ArrayList<>();
        if (json == null) {
            return cards;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                SavedWord card = new SavedWord();
                card.id = obj.optString("id", UUID.randomUUID().toString());
                card.deckId = obj.optString("deck_id", "");
                card.word = obj.optString("word", "");
                card.phonetic = obj.optString("phonetic", "");
                card.meaningVi = obj.optString("meaning_vi", "");
                card.definitionEn = obj.optString("definition_en", "");
                card.exampleEn = obj.optString("example_en", "");
                card.sentence = obj.optString("sentence", "");
                card.createdAt = obj.optLong("created_at", 0L);
                card.updatedAt = obj.optLong("updated_at", 0L);
                card.deletedAt = obj.optLong("deleted_at", 0L);
                cards.add(card);
            }
        } catch (Exception error) {
            Log.w(TAG, "Dữ liệu thẻ từ bị hỏng, bắt đầu lại", error);
        }
        return cards;
    }

    private void write(List<SavedWord> cards) {
        JSONArray array = new JSONArray();
        for (SavedWord card : cards) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", card.id);
                obj.put("deck_id", card.deckId);
                obj.put("word", card.word);
                obj.put("phonetic", card.phonetic);
                obj.put("meaning_vi", card.meaningVi);
                obj.put("definition_en", card.definitionEn);
                obj.put("example_en", card.exampleEn);
                obj.put("sentence", card.sentence);
                obj.put("created_at", card.createdAt);
                obj.put("updated_at", card.updatedAt);
                obj.put("deleted_at", card.deletedAt);
            } catch (Exception ignored) {
                continue;
            }
            array.put(obj);
        }
        prefs().edit().putString(KEY_CARDS, array.toString()).apply();
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
