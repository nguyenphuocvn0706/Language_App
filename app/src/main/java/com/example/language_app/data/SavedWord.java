package com.example.language_app.data;

import com.example.language_app.utils.SrsScheduler;

/**
 * Một từ đã lưu vào bộ thẻ.
 *
 * <p>Cấu trúc bám theo schema sẽ dùng khi đồng bộ lên máy chủ: id do thiết bị sinh,
 * cùng với {@code createdAt}/{@code updatedAt}/{@code deletedAt} để sau này có thể
 * hợp nhất nhiều thiết bị mà không cần khoá tự tăng, kèm các trường SRS để theo dõi
 * tiến độ học trên máy.
 */
public final class SavedWord {

    public static final int STATE_LEARNING = 0;
    public static final int STATE_REMEMBERED = 1;
    public static final int STATE_MASTERED = 2;

    public String id;
    public String deckId;
    public String word;
    public String phonetic;
    public String meaningVi;
    public String definitionEn;
    public String exampleEn;
    public String exampleVi;
    public String sentence;
    public long createdAt;
    public long updatedAt;
    /** 0 nghĩa là còn hiệu lực; khác 0 là đã xoá mềm và chờ đồng bộ. */
    public long deletedAt;

    // SRS progress fields (backward-compatible defaults for cards saved earlier).
    public int srsState = STATE_LEARNING;
    public long nextReviewAt = 0L;
    public long lastReviewedAt = 0L;
    public int intervalDays = 0;
    public float easeFactor = SrsScheduler.DEFAULT_EASE;
    public int repetitions = 0;
    public int lapses = 0;

    public SavedWord() {
    }

    public SavedWord(String word) {
        this.word = word;
    }
}
