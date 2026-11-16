package com.example.language_app.data;

import android.content.Context;

import com.example.language_app.DeckStore;

import java.util.List;

/**
 * Ghép {@link LocalCardRepository} với {@link DeckStore}: lưu từ và cập nhật số lượng
 * hiển thị của bộ thẻ trong một lần gọi.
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

    /** Lưu thẻ từ; tự điền bộ thẻ mặc định và tăng số lượng của bộ thẻ khi là từ mới. */
    public static void save(Context context, SavedWord card, CardRepository.Callback callback) {
        if (card.deckId == null || card.deckId.isEmpty()) {
            card.deckId = defaultDeckId(context);
        }
        LocalCardRepository repository = new LocalCardRepository(context);
        boolean existed = repository.contains(card.deckId, card.word);

        repository.save(card, new CardRepository.Callback() {
            @Override
            public void onSaved(SavedWord saved) {
                if (!existed) {
                    bumpDeck(context, saved.deckId);
                }
                callback.onSaved(saved);
            }

            @Override
            public void onError(Exception error) {
                callback.onError(error);
            }
        });
    }

    private static void bumpDeck(Context context, String deckId) {
        List<DeckStore.Deck> decks = DeckStore.load(context);
        for (DeckStore.Deck deck : decks) {
            if (deckId.equals(deck.id)) {
                deck.total += 1;
                deck.learning += 1;
                DeckStore.save(context, decks);
                return;
            }
        }
    }
}
