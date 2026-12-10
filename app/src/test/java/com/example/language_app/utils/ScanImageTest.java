package com.example.language_app.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScanImageTest {

    @Test
    public void keepsSmallImagesAtFullSize() {
        assertEquals(1, ScanImage.sampleSize(1000, 800));
        assertEquals(1, ScanImage.sampleSize(2048, 1024));
    }

    @Test
    public void shrinksImagesThatExceedTheLimitByOnePixel() {
        // 2049 / 1 vẫn lớn hơn 2048 nên phải giảm một bậc.
        assertEquals(2, ScanImage.sampleSize(2049, 1000));
    }

    @Test
    public void halvesImagesThatAreTwiceTheLimit() {
        assertEquals(2, ScanImage.sampleSize(4096, 3072));
        assertEquals(2, ScanImage.sampleSize(4096, 4096));
    }

    @Test
    public void movesToTheNextPowerOfTwoWhenHalvingIsNotEnough() {
        assertEquals(4, ScanImage.sampleSize(4097, 3072));
        assertEquals(4, ScanImage.sampleSize(8000, 6000));
        assertEquals(4, ScanImage.sampleSize(8192, 8192));
    }

    @Test
    public void mapsViewfinderFromPreviewToPortraitPhoto() {
        // Preview 570x380 hiển thị ảnh 3000x4000 theo fillCenter: ảnh cao hơn nên
        // phần thừa trên/dưới bị cắt, khung ngắm nằm giữa theo chiều dọc.
        ScanImage.Crop crop = new ScanImage.Crop(35, 105, 535, 295, 570, 380, false);

        assertArrayEquals(new int[]{184, 1553, 2816, 2553},
                ScanImage.cropBounds(3000, 4000, crop));
    }

    @Test
    public void mirrorsTheCropForTheFrontCamera() {
        ScanImage.Crop crop = new ScanImage.Crop(0, 0, 100, 100, 570, 380, true);

        assertArrayEquals(new int[]{2474, 1000, 3000, 1526},
                ScanImage.cropBounds(3000, 4000, crop));
    }

    @Test
    public void skipsCropsThatAreTooSmallToBeUseful() {
        ScanImage.Crop crop = new ScanImage.Crop(0, 0, 1, 1, 570, 380, false);

        assertNull(ScanImage.cropBounds(3000, 4000, crop));
    }

    @Test
    public void neverLeavesTheLongestSideAboveTheLimit() {
        int[][] sizes = {
                {2049, 1000},
                {3000, 4000},
                {4097, 100},
                {6000, 8000},
                {9000, 9000},
                {12000, 3000},
        };
        for (int[] size : sizes) {
            int sample = ScanImage.sampleSize(size[0], size[1]);
            int longest = Math.max(size[0], size[1]);
            int decoded = (longest + sample - 1) / sample;
            assertTrue("sample=" + sample + " for " + size[0] + "x" + size[1],
                    decoded <= 2048);
        }
    }
}
