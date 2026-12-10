package com.example.language_app.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Logic thuần Java cho việc chuẩn hoá/hợp nhất nhãn đồ vật (COCO + ImageNet + Gemini)
 * và tính toạ độ nhãn nổi trên ảnh (không phụ thuộc Android framework để dễ kiểm thử đơn vị).
 */
public final class ObjectOverlayLayout {

    public static final int MAX_OBJECTS = 6;

    /** Ngưỡng tối thiểu cho kết quả phân loại ImageNet khi đã có vật thể từ ObjectDetector. */
    private static final float CLASSIFIER_THRESHOLD_WITH_DETECTIONS = 0.22f;
    /** Ngưỡng tối thiểu cho kết quả phân loại ImageNet khi ObjectDetector không bắt được vật nào. */
    private static final float CLASSIFIER_THRESHOLD_ALONE = 0.15f;

    /**
     * Bảng chuyển tên kỹ thuật của COCO / ImageNet sang từ vựng tiếng Anh tự nhiên cho người học
     * (đồng thời giúp bộ dịch ngoại tuyến Anh → Việt dịch đúng ngữ cảnh đồ vật, ví dụ
     * "computer mouse" → "chuột máy tính" thay vì "con chuột").
     */
    private static final Map<String, String> MODEL_LABEL_MAP;

    static {
        Map<String, String> map = new HashMap<>();
        map.put("mouse", "computer mouse");
        map.put("computer mouse", "computer mouse");
        map.put("electric fan", "electric fan");
        map.put("blower", "electric fan");
        map.put("computer keyboard", "keyboard");
        map.put("typewriter keyboard", "keyboard");
        map.put("space bar", "keyboard");
        map.put("keypad", "keyboard");
        map.put("cell phone", "mobile phone");
        map.put("cellular telephone", "mobile phone");
        map.put("cellular phone", "mobile phone");
        map.put("notebook", "laptop");
        map.put("laptop computer", "laptop");
        map.put("desktop computer", "computer");
        map.put("hand-held computer", "tablet");
        map.put("tv", "television");
        map.put("crt screen", "monitor");
        map.put("screen", "monitor");
        map.put("coffee mug", "coffee mug");
        map.put("water bottle", "water bottle");
        map.put("water jug", "pitcher");
        map.put("pot", "potted plant");
        map.put("flowerpot", "potted plant");
        map.put("potted plant", "potted plant");
        map.put("ballpoint", "pen");
        map.put("ballpoint pen", "pen");
        map.put("fountain pen", "fountain pen");
        map.put("quill", "pen");
        map.put("rubber eraser", "eraser");
        map.put("pencil box", "pencil case");
        map.put("rule", "ruler");
        map.put("book jacket", "book");
        map.put("comic book", "book");
        map.put("sunglass", "sunglasses");
        map.put("dark glasses", "sunglasses");
        map.put("eyeglasses", "glasses");
        map.put("table lamp", "table lamp");
        map.put("lampshade", "lamp");
        map.put("hair drier", "hair dryer");
        map.put("analog clock", "clock");
        map.put("wall clock", "wall clock");
        map.put("digital clock", "digital clock");
        map.put("digital watch", "watch");
        map.put("remote", "remote control");
        map.put("loudspeaker", "speaker");
        map.put("microphone", "microphone");
        map.put("joystick", "game controller");
        map.put("modem", "router");
        map.put("wallet", "wallet");
        map.put("back pack", "backpack");
        map.put("knapsack", "backpack");
        map.put("folding chair", "chair");
        map.put("rocking chair", "chair");
        map.put("studio couch", "sofa");
        map.put("couch", "sofa");
        map.put("dining table", "table");
        map.put("washbasin", "sink");
        map.put("frying pan", "frying pan");
        map.put("soup bowl", "bowl");
        map.put("mixing bowl", "bowl");
        map.put("running shoe", "shoe");
        map.put("loafer", "shoe");
        map.put("teddy", "teddy bear");
        map.put("ipod", "music player");
        map.put("cassette player", "music player");
        map.put("cd player", "music player");
        MODEL_LABEL_MAP = Collections.unmodifiableMap(map);
    }

    /** Các nhãn không phải đồ vật cụ thể nên bỏ qua khi đã có đồ vật khác. */
    private static final Set<String> NON_OBJECT_LABELS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    "person", "web site", "menu", "crossword puzzle", "jigsaw puzzle",
                    "street sign", "traffic light", "background", "unknown"
            )));

    public static final class ChipSpec {
        public final int[] box2d;
        public final int width;
        public final int height;

        public ChipSpec(int[] box2d, int width, int height) {
            this.box2d = box2d;
            this.width = Math.max(0, width);
            this.height = Math.max(0, height);
        }
    }

    public static final class ChipPosition {
        public final int x;
        public final int y;

        public ChipPosition(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    private ObjectOverlayLayout() {
    }

    /**
     * Chuẩn hoá nhãn thô từ COCO / ImageNet thành từ vựng tiếng Anh tự nhiên.
     * Ví dụ: {@code "electric fan, blower"} → {@code "electric fan"},
     * {@code "mouse"} → {@code "computer mouse"}.
     */
    public static String normalizeModelLabel(String rawLabel) {
        if (rawLabel == null) return "";
        String trimmed = rawLabel.trim();
        if (trimmed.isEmpty()) return "";

        // ImageNet dùng dấu phẩy phân tách đồng nghĩa ("mouse, computer mouse").
        String[] parts = trimmed.split(",");
        for (String part : parts) {
            String candidate = cleanWord(part).toLowerCase(Locale.ROOT);
            if (MODEL_LABEL_MAP.containsKey(candidate)) {
                return MODEL_LABEL_MAP.get(candidate);
            }
        }

        String primary = cleanWord(parts[0]).toLowerCase(Locale.ROOT);
        if (primary.isEmpty()) return "";
        return MODEL_LABEL_MAP.getOrDefault(primary, primary);
    }

    /**
     * Hợp nhất kết quả từ {@code ObjectDetector} (COCO, có hộp bao) và
     * {@code ImageClassifier} (ImageNet 1000 lớp, phủ rộng các đồ vật như quạt điện):
     * <ul>
     *     <li>Giữ hộp bao từ ObjectDetector khi hai mô hình cùng nhận ra một vật.</li>
     *     <li>Bổ sung các đồ vật ImageNet rõ nét mà COCO không có (ví dụ {@code electric fan}).</li>
     *     <li>Bỏ nhãn không phải đồ vật (như {@code person}) khi đã có đồ vật thật.</li>
     *     <li>Sắp xếp theo độ tin cậy giảm dần và giới hạn tối đa {@code maxCount}.</li>
     * </ul>
     */
    public static List<DetectedObject> mergeOnDeviceResults(List<DetectedObject> detected,
                                                            List<DetectedObject> classified,
                                                            int maxCount) {
        if (maxCount <= 0) return Collections.emptyList();

        Map<String, DetectedObject> merged = new LinkedHashMap<>();

        if (detected != null) {
            for (DetectedObject item : detected) {
                if (item == null) continue;
                String word = normalizeModelLabel(item.word);
                if (word.isEmpty()) continue;
                DetectedObject normalized = withNormalizedWord(item, word);
                DetectedObject existing = merged.get(word);
                if (existing == null || normalized.confidence > existing.confidence) {
                    merged.put(word, normalized);
                }
            }
        }

        boolean hasNonPersonDetector = hasNonIgnoredObject(merged.keySet());
        float clsThreshold = hasNonPersonDetector
                ? CLASSIFIER_THRESHOLD_WITH_DETECTIONS
                : CLASSIFIER_THRESHOLD_ALONE;

        if (classified != null) {
            for (DetectedObject item : classified) {
                if (item == null || item.confidence < clsThreshold) continue;
                String word = normalizeModelLabel(item.word);
                if (word.isEmpty()) continue;
                DetectedObject existing = merged.get(word);
                if (existing != null) {
                    // Giữ lại box2d của ObjectDetector nhưng cập nhật độ tin cậy cao hơn.
                    if (item.confidence > existing.confidence) {
                        merged.put(word, new DetectedObject(
                                existing.word, existing.meaningVi, existing.phonetic, existing.cefr,
                                existing.definitionEn, existing.exampleEn, item.confidence,
                                existing.box2d, true));
                    }
                } else {
                    merged.put(word, withNormalizedWord(item, word));
                }
            }
        }

        List<DetectedObject> all = new ArrayList<>(merged.values());
        List<DetectedObject> concrete = new ArrayList<>();
        for (DetectedObject item : all) {
            if (!NON_OBJECT_LABELS.contains(item.word.toLowerCase(Locale.ROOT))) {
                concrete.add(item);
            }
        }
        List<DetectedObject> result = concrete.isEmpty() ? all : concrete;

        result.sort((a, b) -> {
            int cmp = Float.compare(b.confidence, a.confidence);
            if (cmp != 0) return cmp;
            return Boolean.compare(b.hasBox(), a.hasBox());
        });

        if (result.size() > maxCount) {
            return new ArrayList<>(result.subList(0, maxCount));
        }
        return result;
    }

    private static boolean hasNonIgnoredObject(Set<String> keys) {
        for (String key : keys) {
            if (!NON_OBJECT_LABELS.contains(key)) return true;
        }
        return false;
    }

    private static DetectedObject withNormalizedWord(DetectedObject item, String word) {
        if (word.equals(item.word)) return item;
        return new DetectedObject(word, item.meaningVi, item.phonetic, item.cefr,
                item.definitionEn, item.exampleEn, item.confidence, item.box2d, item.onDevice);
    }

    /**
     * Chuẩn hoá khoảng trắng, bỏ trùng lặp không phân biệt hoa thường và giới hạn số lượng.
     */
    public static List<DetectedObject> normalizeAndCap(List<DetectedObject> raw, int maxCount) {
        if (raw == null || raw.isEmpty() || maxCount <= 0) {
            return Collections.emptyList();
        }
        Map<String, DetectedObject> unique = new LinkedHashMap<>();
        for (DetectedObject item : raw) {
            if (item == null) continue;
            String cleaned = cleanWord(item.word);
            if (cleaned.isEmpty()) continue;
            String key = cleaned.toLowerCase(Locale.ROOT);
            if (unique.containsKey(key)) continue;

            DetectedObject normalized = cleaned.equals(item.word)
                    ? item
                    : new DetectedObject(cleaned, item.meaningVi, item.phonetic, item.cefr,
                    item.definitionEn, item.exampleEn, item.confidence, item.box2d, item.onDevice);
            unique.put(key, normalized);
            if (unique.size() >= maxCount) break;
        }
        return new ArrayList<>(unique.values());
    }

    public static String cleanWord(String word) {
        if (word == null) return "";
        return word.trim().replaceAll("\\s+", " ");
    }

    /**
     * Tính vị trí (x, y) cho từng nhãn nổi theo hộp bao [ymin, xmin, ymax, xmax] (0..1000),
     * đảm bảo nằm gọn trong khung ảnh và đẩy nhẹ theo chiều dọc để các nhãn không đè lên nhau.
     */
    public static List<ChipPosition> placeChips(List<ChipSpec> specs,
                                                int containerWidth,
                                                int containerHeight,
                                                int margin,
                                                int gap) {
        if (specs == null || specs.isEmpty() || containerWidth <= 0 || containerHeight <= 0) {
            return Collections.emptyList();
        }
        int safeMargin = Math.max(0, margin);
        int safeGap = Math.max(0, gap);
        List<ChipPosition> placed = new ArrayList<>(specs.size());
        List<int[]> rects = new ArrayList<>(specs.size());

        for (ChipSpec spec : specs) {
            int maxX = Math.max(safeMargin, containerWidth - spec.width - safeMargin);
            int maxY = Math.max(safeMargin, containerHeight - spec.height - safeMargin);

            int targetX;
            int targetY;
            if (spec.box2d != null && spec.box2d.length == 4
                    && spec.box2d[2] > spec.box2d[0] && spec.box2d[3] > spec.box2d[1]) {
                float centerX = ((spec.box2d[1] + spec.box2d[3]) / 2f) / 1000f * containerWidth;
                float anchorY = (spec.box2d[0] + (spec.box2d[2] - spec.box2d[0]) * 0.35f)
                        / 1000f * containerHeight;
                targetX = Math.round(centerX - spec.width / 2f);
                targetY = Math.round(anchorY - spec.height / 2f);
            } else {
                targetX = safeMargin;
                targetY = safeMargin;
            }

            int x = clamp(targetX, safeMargin, maxX);
            int y = clamp(targetY, safeMargin, maxY);

            // Tránh chồng lấn bằng cách dịch xuống dưới; nếu kịch đáy thì thử dịch lên trên.
            if (overlapsAny(x, y, spec.width, spec.height, rects, safeGap)) {
                int downY = resolveVertical(x, y, spec.width, spec.height, rects,
                        safeMargin, maxY, safeGap, true);
                if (!overlapsAny(x, downY, spec.width, spec.height, rects, safeGap)) {
                    y = downY;
                } else {
                    int upY = resolveVertical(x, y, spec.width, spec.height, rects,
                            safeMargin, maxY, safeGap, false);
                    y = upY;
                }
            }

            placed.add(new ChipPosition(x, y));
            rects.add(new int[]{x, y, x + spec.width, y + spec.height});
        }

        return placed;
    }

    private static int resolveVertical(int x, int startY, int w, int h, List<int[]> rects,
                                       int minY, int maxY, int gap, boolean downwards) {
        int y = startY;
        for (int pass = 0; pass < rects.size() + 1; pass++) {
            int[] blocker = firstOverlap(x, y, w, h, rects, gap);
            if (blocker == null) return y;
            int candidate = downwards ? blocker[3] + gap : blocker[1] - h - gap;
            int clamped = clamp(candidate, minY, maxY);
            if (clamped == y) return y;
            y = clamped;
        }
        return y;
    }

    private static boolean overlapsAny(int x, int y, int w, int h, List<int[]> rects, int gap) {
        return firstOverlap(x, y, w, h, rects, gap) != null;
    }

    private static int[] firstOverlap(int x, int y, int w, int h, List<int[]> rects, int gap) {
        int right = x + w;
        int bottom = y + h;
        for (int[] rect : rects) {
            if (x < rect[2] + gap && right + gap > rect[0]
                    && y < rect[3] + gap && bottom + gap > rect[1]) {
                return rect;
            }
        }
        return null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }
}
