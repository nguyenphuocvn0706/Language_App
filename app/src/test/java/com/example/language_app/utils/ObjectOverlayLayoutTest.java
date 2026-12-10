package com.example.language_app.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ObjectOverlayLayoutTest {

    private static DetectedObject aiObject(String word, String meaning, String cefr, int[] box) {
        return new DetectedObject(word, meaning, "/w/", cefr, "def", "ex", 1f, box, false);
    }

    private static DetectedObject onDeviceObject(String word, float confidence, int[] box) {
        return new DetectedObject(word, "", "", "", "", "", confidence, box, true);
    }

    @Test
    public void normalizesCocoAndImageNetLabelsIntoNaturalVocabulary() {
        assertEquals("computer mouse", ObjectOverlayLayout.normalizeModelLabel("mouse"));
        assertEquals("computer mouse",
                ObjectOverlayLayout.normalizeModelLabel("mouse, computer mouse"));
        assertEquals("electric fan",
                ObjectOverlayLayout.normalizeModelLabel("electric fan, blower"));
        assertEquals("keyboard",
                ObjectOverlayLayout.normalizeModelLabel("computer keyboard, keypad"));
        assertEquals("mobile phone", ObjectOverlayLayout.normalizeModelLabel("cell phone"));
        assertEquals("pen",
                ObjectOverlayLayout.normalizeModelLabel("ballpoint, ballpoint pen, ballpen"));
        assertEquals("espresso maker",
                ObjectOverlayLayout.normalizeModelLabel("espresso maker, coffee maker"));
    }

    @Test
    public void mergesDetectorBoxesWithClassifierObjectsAndFiltersPerson() {
        int[] mouseBox = new int[]{100, 250, 750, 680};
        int[] keyboardBox = new int[]{50, 0, 600, 320};

        List<DetectedObject> detected = Arrays.asList(
                onDeviceObject("person", 0.85f, new int[]{0, 0, 900, 900}),
                onDeviceObject("mouse", 0.62f, mouseBox),
                onDeviceObject("keyboard", 0.58f, keyboardBox)
        );
        List<DetectedObject> classified = Arrays.asList(
                onDeviceObject("mouse, computer mouse", 0.88f, null),
                onDeviceObject("electric fan, blower", 0.74f, null),
                onDeviceObject("space bar", 0.12f, null) // dưới ngưỡng -> bỏ qua
        );

        List<DetectedObject> merged = ObjectOverlayLayout.mergeOnDeviceResults(
                detected, classified, ObjectOverlayLayout.MAX_OBJECTS);

        assertEquals(3, merged.size());
        // "computer mouse" hợp nhất: giữ hộp bao từ detector và nâng confidence từ classifier.
        assertEquals("computer mouse", merged.get(0).word);
        assertEquals(0.88f, merged.get(0).confidence, 0.001f);
        assertArrayEquals(mouseBox, merged.get(0).box2d);

        // "electric fan" được bổ sung từ ImageNet.
        assertEquals("electric fan", merged.get(1).word);
        assertFalse(merged.get(1).hasBox());

        // "keyboard" giữ nguyên hộp bao từ detector.
        assertEquals("keyboard", merged.get(2).word);
        assertArrayEquals(keyboardBox, merged.get(2).box2d);
    }

    @Test
    public void usesLowerClassifierThresholdWhenDetectorFindsNothing() {
        List<DetectedObject> classified = Arrays.asList(
                onDeviceObject("electric fan, blower", 0.19f, null),
                onDeviceObject("coffee mug", 0.11f, null)
        );

        List<DetectedObject> merged = ObjectOverlayLayout.mergeOnDeviceResults(
                Collections.emptyList(), classified, ObjectOverlayLayout.MAX_OBJECTS);

        assertEquals(1, merged.size());
        assertEquals("electric fan", merged.get(0).word);
    }

    @Test
    public void deduplicatesCaseInsensitivelyAndCapsAtMax() {
        List<DetectedObject> raw = Arrays.asList(
                aiObject("  cup ", "cốc", "A1", new int[]{100, 100, 300, 300}),
                aiObject("Cup", "tách", "A1", new int[]{200, 200, 400, 400}),
                aiObject("coffee   mug", "cốc cà phê", "A2", null),
                aiObject("book", "sách", "A1", null),
                aiObject("lamp", "đèn", "A1", null),
                aiObject("chair", "ghế", "A1", null),
                aiObject("bottle", "chai", "A1", null),
                aiObject("keyboard", "bàn phím", "A2", null)
        );

        List<DetectedObject> result = ObjectOverlayLayout.normalizeAndCap(raw, 6);
        assertEquals(6, result.size());
        assertEquals("cup", result.get(0).word);
        assertEquals("cốc", result.get(0).meaningVi);
        assertEquals("coffee mug", result.get(1).word);
        assertEquals("bottle", result.get(5).word);
    }

    @Test
    public void formatsSubtitleDifferentlyForAiAndOnDevice() {
        DetectedObject ai = aiObject("cup", "cốc", "A1", null);
        assertEquals("cốc · A1", ai.subtitleText());

        DetectedObject offline = onDeviceObject("cup", 0.924f, null).withMeaningVi("cốc");
        assertEquals("cốc · 92%", offline.subtitleText());

        DetectedObject offlineNoTranslation = onDeviceObject("cup", 0.87f, null);
        assertEquals("87%", offlineNoTranslation.subtitleText());
    }

    @Test
    public void clampsFloatingChipsInsideContainerBounds() {
        List<ObjectOverlayLayout.ChipSpec> specs = Arrays.asList(
                new ObjectOverlayLayout.ChipSpec(new int[]{0, 0, 50, 50}, 120, 40),
                new ObjectOverlayLayout.ChipSpec(new int[]{950, 950, 1000, 1000}, 120, 40)
        );

        List<ObjectOverlayLayout.ChipPosition> positions =
                ObjectOverlayLayout.placeChips(specs, 400, 300, 10, 6);

        assertEquals(2, positions.size());
        assertEquals(10, positions.get(0).x);
        assertEquals(10, positions.get(0).y);
        assertEquals(400 - 120 - 10, positions.get(1).x);
        assertEquals(300 - 40 - 10, positions.get(1).y);
    }

    @Test
    public void separatesOverlappingFloatingChipsVertically() {
        int[] sameBox = new int[]{400, 400, 600, 600};
        List<ObjectOverlayLayout.ChipSpec> specs = Arrays.asList(
                new ObjectOverlayLayout.ChipSpec(sameBox, 100, 36),
                new ObjectOverlayLayout.ChipSpec(sameBox, 100, 36)
        );

        List<ObjectOverlayLayout.ChipPosition> positions =
                ObjectOverlayLayout.placeChips(specs, 400, 400, 8, 6);

        assertEquals(2, positions.size());
        int firstBottom = positions.get(0).y + 36;
        assertTrue("Second chip should not overlap first chip",
                positions.get(1).y >= firstBottom + 6);
    }

    @Test
    public void handlesEmptyInputsSafely() {
        assertTrue(ObjectOverlayLayout.normalizeAndCap(Collections.emptyList(), 6).isEmpty());
        assertTrue(ObjectOverlayLayout.placeChips(Collections.emptyList(), 400, 300, 8, 6).isEmpty());
        assertFalse(aiObject("cup", "cốc", "A1", null).hasBox());
        assertTrue(aiObject("cup", "cốc", "A1", new int[]{10, 20, 200, 300}).hasBox());
    }
}
