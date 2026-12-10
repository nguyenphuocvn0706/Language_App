package com.example.language_app.data;

import java.util.Locale;

/**
 * Một lượt tra cứu được lưu trên thiết bị.
 *
 * <p>Có ba loại tương ứng với bộ lọc trên màn Lịch sử:
 * {@link #TYPE_WORD} (tra từ trong văn bản), {@link #TYPE_TEXT} (dịch đoạn văn)
 * và {@link #TYPE_OBJECT} (nhận diện đồ vật). Dữ liệu được ghi bằng
 * {@link HistoryStore} dưới dạng JSON trong SharedPreferences.
 */
public final class HistoryEntry {

    public static final String TYPE_WORD = "word";
    public static final String TYPE_TEXT = "text";
    public static final String TYPE_OBJECT = "object";

    public String id;
    public String type;
    /** Nội dung chính: từ, đoạn văn gốc hoặc danh sách đồ vật. */
    public String title = "";
    /** Dòng phụ ngắn: phiên âm, nghĩa đồ vật... */
    public String subtitle = "";
    /** Nghĩa / bản dịch đầy đủ. */
    public String detail = "";
    /** Ngữ cảnh: câu chứa từ hoặc nguồn ảnh. */
    public String context = "";
    /** Bản dịch câu / đoạn văn. */
    public String translation = "";
    public long createdAt;

    /**
     * Khoá chống trùng: cùng loại, cùng nội dung và cùng ngữ cảnh thì chỉ giữ
     * một bản ghi (lần tra mới nhất). Nhờ vậy tra lại một từ không làm rối lịch sử.
     */
    public String dedupeKey() {
        return type + "\u0000" + normalize(title) + "\u0000" + normalize(context);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }
}
