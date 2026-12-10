package com.example.language_app.data;

/**
 * Một mục trong lịch sử tra cứu / quét ảnh / nhận diện đồ vật (lưu ngoại tuyến trên máy).
 */
public final class HistoryEntry {

    public static final String TYPE_WORD = "word";
    public static final String TYPE_TEXT = "text";
    public static final String TYPE_OBJECT = "object";

    public String id;
    public String type;
    public String title;
    public String subtitle;
    public String sourceText;
    public String translatedText;
    public String phonetic;
    public String definitionEn;
    public String exampleEn;
    public String exampleVi;
    public String sourceLabel;
    public long timestamp;

    public HistoryEntry() {
    }

    public HistoryEntry(String id, String type, String title, String subtitle,
                        String sourceText, String translatedText, String phonetic,
                        String definitionEn, String exampleEn, String exampleVi,
                        String sourceLabel, long timestamp) {
        this.id = id;
        this.type = type;
        this.title = title == null ? "" : title.trim();
        this.subtitle = subtitle == null ? "" : subtitle.trim();
        this.sourceText = sourceText == null ? "" : sourceText.trim();
        this.translatedText = translatedText == null ? "" : translatedText.trim();
        this.phonetic = phonetic == null ? "" : phonetic.trim();
        this.definitionEn = definitionEn == null ? "" : definitionEn.trim();
        this.exampleEn = exampleEn == null ? "" : exampleEn.trim();
        this.exampleVi = exampleVi == null ? "" : exampleVi.trim();
        this.sourceLabel = sourceLabel == null ? "" : sourceLabel.trim();
        this.timestamp = timestamp;
    }
}
