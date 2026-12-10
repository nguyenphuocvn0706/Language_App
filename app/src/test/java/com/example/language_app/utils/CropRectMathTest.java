package com.example.language_app.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CropRectMathTest {

    @Test
    public void dragsCornersAndEnforcesMinimumSize() {
        CropRectMath.Rect start = new CropRectMath.Rect(0.2f, 0.2f, 0.8f, 0.8f);

        CropRectMath.Rect shrunk = CropRectMath.applyDrag(
                start, CropRectMath.HANDLE_TOP_LEFT, 0.9f, 0.9f);
        assertEquals(0.8f - CropRectMath.MIN_FRACTION, shrunk.left, 0.0001f);
        assertEquals(0.8f - CropRectMath.MIN_FRACTION, shrunk.top, 0.0001f);
        assertEquals(0.8f, shrunk.right, 0.0001f);
        assertEquals(0.8f, shrunk.bottom, 0.0001f);

        CropRectMath.Rect expanded = CropRectMath.applyDrag(
                start, CropRectMath.HANDLE_BOTTOM_RIGHT, 0.5f, 0.5f);
        assertEquals(1f, expanded.right, 0.0001f);
        assertEquals(1f, expanded.bottom, 0.0001f);
    }

    @Test
    public void movesCropBoxWithoutChangingItsSize() {
        CropRectMath.Rect start = new CropRectMath.Rect(0.2f, 0.3f, 0.6f, 0.7f);

        CropRectMath.Rect moved = CropRectMath.applyDrag(
                start, CropRectMath.HANDLE_MOVE, 0.8f, -0.5f);
        assertEquals(0.6f, moved.left, 0.0001f);
        assertEquals(1.0f, moved.right, 0.0001f);
        assertEquals(0.0f, moved.top, 0.0001f);
        assertEquals(0.4f, moved.bottom, 0.0001f);
        assertEquals(start.width(), moved.width(), 0.0001f);
        assertEquals(start.height(), moved.height(), 0.0001f);
    }

    @Test
    public void scalesAroundCenterAndClampsInsideImage() {
        CropRectMath.Rect start = new CropRectMath.Rect(0.3f, 0.3f, 0.7f, 0.7f);

        CropRectMath.Rect grown = CropRectMath.scaleAroundCenter(start, 1.5f);
        assertEquals(0.2f, grown.left, 0.0001f);
        assertEquals(0.8f, grown.right, 0.0001f);
        assertEquals(0.2f, grown.top, 0.0001f);
        assertEquals(0.8f, grown.bottom, 0.0001f);

        CropRectMath.Rect tiny = CropRectMath.scaleAroundCenter(start, 0.01f);
        assertTrue(tiny.width() >= CropRectMath.MIN_FRACTION - 0.0001f);
        assertTrue(tiny.height() >= CropRectMath.MIN_FRACTION - 0.0001f);
    }

    @Test
    public void buildsCenteredSquareAspectOnPortraitAndLandscape() {
        CropRectMath.Rect portraitSquare = CropRectMath.centeredAspectRect(1000, 2000, 1f);
        int[] portraitPx = CropRectMath.toPixelBounds(portraitSquare, 1000, 2000);
        assertEquals(portraitPx[2] - portraitPx[0], portraitPx[3] - portraitPx[1]);

        CropRectMath.Rect landscapeFourThree = CropRectMath.centeredAspectRect(2000, 1000, 4f / 3f);
        int[] px = CropRectMath.toPixelBounds(landscapeFourThree, 2000, 1000);
        float actualRatio = (float) (px[2] - px[0]) / (px[3] - px[1]);
        assertEquals(4f / 3f, actualRatio, 0.02f);
    }

    @Test
    public void four90DegreeRotationsRestoreOriginalRect() {
        CropRectMath.Rect original = new CropRectMath.Rect(0.1f, 0.2f, 0.65f, 0.75f);
        CropRectMath.Rect rotated = original;
        for (int i = 0; i < 4; i++) {
            rotated = CropRectMath.rotate90Clockwise(rotated);
        }
        assertEquals(original.left, rotated.left, 0.0001f);
        assertEquals(original.top, rotated.top, 0.0001f);
        assertEquals(original.right, rotated.right, 0.0001f);
        assertEquals(original.bottom, rotated.bottom, 0.0001f);
    }

    @Test
    public void convertsBetweenPixelBoundsAndNormalizedRect() {
        int[] expected = new int[]{200, 400, 800, 1600};
        CropRectMath.Rect normalized = CropRectMath.fromPixelBounds(expected, 1000, 2000);
        assertArrayEquals(expected, CropRectMath.toPixelBounds(normalized, 1000, 2000));
    }
}
