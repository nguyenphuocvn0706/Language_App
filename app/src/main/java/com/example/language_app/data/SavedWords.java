package com.example.language_app.data;

import android.content.Context;

import com.example.language_app.DeckStore;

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
        new LocalCardRepository(context).save(card, callback);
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
