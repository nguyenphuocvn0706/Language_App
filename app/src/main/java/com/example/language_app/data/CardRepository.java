package com.example.language_app.data;

import com.example.language_app.utils.SrsScheduler;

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

    /** Các từ đến hạn ôn của một bộ thẻ tại thời điểm {@code nowMs}. */
    List<SavedWord> dueCards(String deckId, long nowMs);

    /** Ghi nhận kết quả một lần ôn thẻ theo thuật toán SRS. */
    SavedWord recordReview(String id, SrsScheduler.Rating rating, long nowMs);

    /** Kiểm tra nhanh để tránh lưu trùng. */
    boolean contains(String deckId, String word);
}
