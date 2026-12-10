package com.example.language_app.utils;

import java.util.Locale;

/**
 * Một đồ vật được nhận diện từ ảnh (bởi Gemini Vision hoặc ML Kit trên thiết bị).
 */
public final class DetectedObject {

    public final String word;
    public final String meaningVi;
    public final String phonetic;
    public final String cefr;
    public final String definitionEn;
    public final String exampleEn;
    /** Độ tin cậy 0..1 (dùng cho ML Kit trên thiết bị; Gemini để 0 hoặc 1). */
    public final float confidence;
    /** Toạ độ hộp bao chuẩn hoá [ymin, xmin, ymax, xmax] trong [0..1000], hoặc null. */
    public final int[] box2d;
    /** true nếu phát hiện hoàn toàn trên thiết bị bằng ML Kit. */
    public final boolean onDevice;

    public DetectedObject(String word, String meaningVi, String phonetic, String cefr,
                          String definitionEn, String exampleEn, float confidence,
                          int[] box2d, boolean onDevice) {
        this.word = word == null ? "" : word.trim();
        this.meaningVi = meaningVi == null ? "" : meaningVi.trim();
        this.phonetic = phonetic == null ? "" : phonetic.trim();
        this.cefr = cefr == null ? "" : cefr.trim();
        this.definitionEn = definitionEn == null ? "" : definitionEn.trim();
        this.exampleEn = exampleEn == null ? "" : exampleEn.trim();
        this.confidence = confidence;
        this.box2d = box2d == null ? null : box2d.clone();
        this.onDevice = onDevice;
    }

    public boolean hasBox() {
        return box2d != null
                && box2d.length == 4
                && box2d[2] > box2d[0]
                && box2d[3] > box2d[1];
    }

    public DetectedObject withMeaningVi(String newMeaningVi) {
        return new DetectedObject(word, newMeaningVi, phonetic, cefr,
                definitionEn, exampleEn, confidence, box2d, onDevice);
    }

    /** Dòng phụ hiển thị trong danh sách: "cốc · A1" (AI) hoặc "cốc · 92%" (trên thiết bị). */
    public String subtitleText() {
        if (onDevice) {
            int percent = Math.round(Math.max(0f, Math.min(1f, confidence)) * 100f);
            String pct = percent > 0 ? percent + "%" : "";
            if (!meaningVi.isEmpty() && !pct.isEmpty()) {
                return meaningVi + " · " + pct;
            }
            return !meaningVi.isEmpty() ? meaningVi : pct;
        }
        if (!meaningVi.isEmpty() && !cefr.isEmpty()) {
            return meaningVi + " · " + cefr;
        }
        return !meaningVi.isEmpty() ? meaningVi : cefr;
    }

    public String normalizedKey() {
        return word.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }
}
