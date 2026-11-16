package com.example.language_app.data;

import java.util.List;

/**
 * Nơi lưu từ vựng của người dùng.
 *
 * <p>Hiện chỉ có bản local-first trên thiết bị. Khi có backend, chỉ cần thêm một
 * implementation gọi API rồi bọc lại hai lớp (local + remote) mà không phải sửa UI.
 */
public interface CardRepository {

    interface Callback {
        void onSaved(SavedWord card);

        void onError(Exception error);
    }

    /** Thêm mới hoặc cập nhật từ đã có trong cùng bộ thẻ. */
    void save(SavedWord card, Callback callback);

    /** Xoá mềm: giữ lại bản ghi để đồng bộ sau này. */
    void delete(String id, Callback callback);

    /** Các từ còn hiệu lực của một bộ thẻ, mới nhất trước. */
    List<SavedWord> activeCards(String deckId);

    /** Kiểm tra nhanh để tránh lưu trùng. */
    boolean contains(String deckId, String word);
}
