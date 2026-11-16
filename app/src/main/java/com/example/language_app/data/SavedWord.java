package com.example.language_app.data;

/**
 * Một từ đã lưu vào bộ thẻ.
 *
 * <p>Cấu trúc bám theo schema sẽ dùng khi đồng bộ lên máy chủ: id do thiết bị sinh,
 * cùng với {@code createdAt}/{@code updatedAt}/{@code deletedAt} để sau này có thể
 * hợp nhất nhiều thiết bị mà không cần khoá tự tăng.
 */
public final class SavedWord {

    public String id;
    public String deckId;
    public String word;
    public String phonetic;
    public String meaningVi;
    public String definitionEn;
    public String exampleEn;
    public String sentence;
    public long createdAt;
    public long updatedAt;
    /** 0 nghĩa là còn hiệu lực; khác 0 là đã xoá mềm và chờ đồng bộ. */
    public long deletedAt;

    public SavedWord() {
    }

    public SavedWord(String word) {
        this.word = word;
    }
}
