package com.example.language_app.data;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import com.example.language_app.AuthApi;
import com.example.language_app.DeckStore;
import com.example.language_app.utils.AuthGate;
import org.json.JSONObject;
import com.example.language_app.utils.SrsScheduler;

import java.util.List;

/**
 * Ghép {@link LocalCardRepository} với {@link DeckStore}: lưu từ, chọn bộ thẻ mặc
 * định và tính số lượng hiển thị theo tiến độ SRS thật.
 */
public final class SavedWords {

    private SavedWords() {
    }

    /**
     * Bộ thẻ mặc định khi người dùng chưa chọn: bộ đầu tiên trong danh sách (được seed
     * sẵn là "Everyday English").
     */
    public static String defaultDeckId(Context context) {
        List<DeckStore.Deck> decks = DeckStore.load(context);
        return decks.isEmpty() ? "seed-everyday" : decks.get(0).id;
    }

    /** Lưu thẻ từ; tự điền bộ thẻ mặc định nếu người gọi không chọn bộ. */
    public static void save(Context context, SavedWord card, CardRepository.Callback callback) {
        if (!AuthGate.isSignedIn(context)) {
            callback.onError(new IllegalStateException("Cần đăng nhập để lưu từ"));
            return;
        }
        if (card.deckId == null || card.deckId.isEmpty()) {
            card.deckId = defaultDeckId(context);
        }
        if ("seed-everyday".equals(card.deckId)) {
            List<DeckStore.Deck> decks = DeckStore.load(context);
            if (decks.isEmpty()) {
                // Chỉ tạo bộ mặc định khi người dùng thật sự lưu từ đầu tiên.
                decks.add(new DeckStore.Deck("seed-everyday", "Từ đã lưu",
                        "Các từ bạn đã lưu", "cup"));
                DeckStore.save(context, decks);
            }
        }
        new LocalCardRepository(context).save(card, new CardRepository.Callback() {
            @Override
            public void onSaved(SavedWord saved) {
                callback.onSaved(saved);
                if (!(context instanceof Activity)) return;
                Activity activity = (Activity) context;
                if (context.getSharedPreferences("auth", Context.MODE_PRIVATE)
                        .getString("token", "").isEmpty()) return;
                JSONObject request = new JSONObject();
                try {
                    request.put("deckId", saved.deckId);
                    request.put("word", saved.word);
                    request.put("phonetic", saved.phonetic == null ? "" : saved.phonetic);
                    request.put("meaningVi", saved.meaningVi == null ? "" : saved.meaningVi);
                    request.put("definitionEn", saved.definitionEn == null ? "" : saved.definitionEn);
                    request.put("exampleEn", saved.exampleEn == null ? "" : saved.exampleEn);
                    request.put("sentence", saved.sentence == null ? "" : saved.sentence);
                } catch (Exception error) {
                    Log.w("SavedWords", "Không tạo được yêu cầu đồng bộ", error);
                    return;
                }
                AuthApi.authenticated(activity, "POST", "/api/words", request, (status, body) -> {
                    if (status != 201) {
                        Log.w("SavedWords", "Từ đã lưu trên máy nhưng chưa đồng bộ: "
                                + body.optString("error", "HTTP " + status));
                    }
                });
            }

            @Override
            public void onError(Exception error) {
                callback.onError(error);
            }
        });
    }

    /**
     * Danh sách bộ thẻ kèm số liệu tính trực tiếp từ trạng thái SRS của các thẻ còn hiệu lực.
     */
    public static List<DeckStore.Deck> decksWithCounts(Context context) {
        List<DeckStore.Deck> decks = DeckStore.load(context);
        LocalCardRepository repository = new LocalCardRepository(context);
        long now = System.currentTimeMillis();
        for (DeckStore.Deck deck : decks) {
            List<SavedWord> cards = repository.activeCards(deck.id);
            int due = 0;
            int learning = 0;
            int remembered = 0;
            int mastered = 0;
            for (SavedWord card : cards) {
                if (SrsScheduler.isDue(card, now)) {
                    due++;
                }
                if (card.srsState == SavedWord.STATE_MASTERED) {
                    mastered++;
                } else if (card.srsState == SavedWord.STATE_REMEMBERED) {
                    remembered++;
                } else {
                    learning++;
                }
            }
            deck.total = cards.size();
            deck.due = due;
            deck.learning = learning;
            deck.remembered = remembered;
            deck.mastered = mastered;
        }
        return decks;
    }
}
