package com.example.language_app.utils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Giải mã JSON kết quả nhận diện đồ vật từ Gemini Vision thành danh sách {@link DetectedObject}.
 */
public final class ObjectRecognitionParser {

    private static final Set<String> VALID_CEFR = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("A1", "A2", "B1", "B2", "C1", "C2")));

    private ObjectRecognitionParser() {
    }

    public static List<DetectedObject> parseGeminiJson(String rawJson) throws JSONException {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String cleaned = stripCodeFence(rawJson.trim());
        JSONObject root = new JSONObject(cleaned);
        JSONArray array = root.optJSONArray("objects");
        if (array == null || array.length() == 0) {
            return Collections.emptyList();
        }

        List<DetectedObject> parsed = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.optJSONObject(i);
            if (obj == null) continue;

            String word = ObjectOverlayLayout.cleanWord(obj.optString("word", ""));
            if (word.isEmpty()) continue;

            String meaningVi = obj.optString("meaning_vi", "").trim();
            String phonetic = obj.optString("phonetic", "").trim();
            String cefr = normalizeCefr(obj.optString("cefr", ""));
            String definitionEn = obj.optString("definition_en", "").trim();
            String exampleEn = obj.optString("example_en", "").trim();
            int[] box = parseBox(obj.optJSONArray("box_2d"));

            parsed.add(new DetectedObject(
                    word,
                    meaningVi,
                    phonetic,
                    cefr,
                    definitionEn,
                    exampleEn,
                    1f,
                    box,
                    false
            ));
        }
        return ObjectOverlayLayout.normalizeAndCap(parsed, ObjectOverlayLayout.MAX_OBJECTS);
    }

    private static int[] parseBox(JSONArray boxArray) {
        if (boxArray == null || boxArray.length() != 4) return null;
        int ymin = clampCoord(boxArray.optInt(0, -1));
        int xmin = clampCoord(boxArray.optInt(1, -1));
        int ymax = clampCoord(boxArray.optInt(2, -1));
        int xmax = clampCoord(boxArray.optInt(3, -1));
        if (ymin < 0 || xmin < 0 || ymax <= ymin || xmax <= xmin) {
            return null;
        }
        return new int[]{ymin, xmin, ymax, xmax};
    }

    private static int clampCoord(int value) {
        if (value < 0) return 0;
        return Math.min(value, 1000);
    }

    private static String normalizeCefr(String raw) {
        if (raw == null) return "";
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        return VALID_CEFR.contains(upper) ? upper : "";
    }

    private static String stripCodeFence(String text) {
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            if (firstNewline >= 0) {
                text = text.substring(firstNewline + 1);
            }
            if (text.endsWith("```")) {
                text = text.substring(0, text.length() - 3);
            }
        }
        return text.trim();
    }
}
