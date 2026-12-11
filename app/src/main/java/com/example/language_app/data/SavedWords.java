package com.example.language_app.data;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import com.example.language_app.AuthApi;
import com.example.language_app.DeckStore;
import org.json.JSONObject;

import java.util.List;

/**
 * Ghép {@link LocalCardRepository} với {@link DeckStore}: lưu từ, chọn bộ thẻ mặc
 * định và tính số lượng hiển thị từ dữ liệu thật thay vì các con số seed.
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
     * Danh sách bộ thẻ kèm số liệu tính từ các thẻ còn hiệu lực.
     *
     * <p>Chưa có lịch ôn tập nên mọi thẻ đều được coi là đang học và đến hạn ôn.
     * Nhờ vậy số trên thư viện luôn khớp với số từ người dùng thực sự đã lưu.
     */
    public static List<DeckStore.Deck> decksWithCounts(Context context) {
        List<DeckStore.Deck> decks = DeckStore.load(context);
        LocalCardRepository repository = new LocalCardRepository(context);
        for (DeckStore.Deck deck : decks) {
            int total = repository.activeCards(deck.id).size();
            deck.total = total;
            deck.due = total;
            deck.learning = total;
            deck.remembered = 0;
            deck.mastered = 0;
        }
        return decks;
    }
}
