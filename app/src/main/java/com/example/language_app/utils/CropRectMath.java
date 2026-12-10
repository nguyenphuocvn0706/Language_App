package com.example.language_app.utils;

/**
 * Các phép toán thuần Java cho khung cắt ảnh chuẩn hoá trong đoạn [0..1]:
 * kéo 4 góc, kéo 4 cạnh, di chuyển khung, thu phóng quanh tâm, áp tỷ lệ nhanh
 * và quy đổi sang toạ độ pixel thực của bitmap.
 */
public final class CropRectMath {

    public static final int HANDLE_NONE = 0;
    public static final int HANDLE_MOVE = 1;
    public static final int HANDLE_TOP_LEFT = 2;
    public static final int HANDLE_TOP_RIGHT = 3;
    public static final int HANDLE_BOTTOM_LEFT = 4;
    public static final int HANDLE_BOTTOM_RIGHT = 5;
    public static final int HANDLE_LEFT = 6;
    public static final int HANDLE_TOP = 7;
    public static final int HANDLE_RIGHT = 8;
    public static final int HANDLE_BOTTOM = 9;

    /** Kích thước cạnh tối thiểu theo tỷ lệ ảnh (tránh khung bị sụp về 0). */
    public static final float MIN_FRACTION = 0.08f;

    public static final class Rect {
        public final float left;
        public final float top;
        public final float right;
        public final float bottom;

        public Rect(float left, float top, float right, float bottom) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        public float width() {
            return right - left;
        }

        public float height() {
            return bottom - top;
        }
    }

    private CropRectMath() {
    }

    /** Khung mặc định cho ảnh chọn từ thư viện (trừ nhẹ viền 6% để dễ kéo góc). */
    public static Rect defaultGalleryRect() {
        return new Rect(0.06f, 0.06f, 0.94f, 0.94f);
    }

    public static Rect fullRect() {
        return new Rect(0f, 0f, 1f, 1f);
    }

    /**
     * Đảm bảo khung hợp lệ nằm gọn trong [0..1] và đạt kích thước tối thiểu.
     */
    public static Rect sanitize(float left, float top, float right, float bottom) {
        float l = clamp01(Math.min(left, right));
        float r = clamp01(Math.max(left, right));
        float t = clamp01(Math.min(top, bottom));
        float b = clamp01(Math.max(top, bottom));

        if (r - l < MIN_FRACTION) {
            float center = (l + r) / 2f;
            l = clamp01(center - MIN_FRACTION / 2f);
            r = l + MIN_FRACTION;
            if (r > 1f) {
                r = 1f;
                l = 1f - MIN_FRACTION;
            }
        }
        if (b - t < MIN_FRACTION) {
            float center = (t + b) / 2f;
            t = clamp01(center - MIN_FRACTION / 2f);
            b = t + MIN_FRACTION;
            if (b > 1f) {
                b = 1f;
                t = 1f - MIN_FRACTION;
            }
        }
        return new Rect(l, t, r, b);
    }

    /**
     * Cập nhật khung cắt khi người dùng kéo một góc, cạnh hoặc di chuyển cả khung.
     *
     * @param dx độ dịch ngang đã chuẩn hoá theo chiều rộng ảnh
     * @param dy độ dịch dọc đã chuẩn hoá theo chiều cao ảnh
     */
    public static Rect applyDrag(Rect current, int handle, float dx, float dy) {
        if (current == null || handle == HANDLE_NONE) return current;

        float l = current.left;
        float t = current.top;
        float r = current.right;
        float b = current.bottom;

        switch (handle) {
            case HANDLE_MOVE: {
                float w = r - l;
                float h = b - t;
                float newL = clamp(l + dx, 0f, 1f - w);
                float newT = clamp(t + dy, 0f, 1f - h);
                return new Rect(newL, newT, newL + w, newT + h);
            }
            case HANDLE_TOP_LEFT:
                l = clamp(l + dx, 0f, r - MIN_FRACTION);
                t = clamp(t + dy, 0f, b - MIN_FRACTION);
                break;
            case HANDLE_TOP_RIGHT:
                r = clamp(r + dx, l + MIN_FRACTION, 1f);
                t = clamp(t + dy, 0f, b - MIN_FRACTION);
                break;
            case HANDLE_BOTTOM_LEFT:
                l = clamp(l + dx, 0f, r - MIN_FRACTION);
                b = clamp(b + dy, t + MIN_FRACTION, 1f);
                break;
            case HANDLE_BOTTOM_RIGHT:
                r = clamp(r + dx, l + MIN_FRACTION, 1f);
                b = clamp(b + dy, t + MIN_FRACTION, 1f);
                break;
            case HANDLE_LEFT:
                l = clamp(l + dx, 0f, r - MIN_FRACTION);
                break;
            case HANDLE_RIGHT:
                r = clamp(r + dx, l + MIN_FRACTION, 1f);
                break;
            case HANDLE_TOP:
                t = clamp(t + dy, 0f, b - MIN_FRACTION);
                break;
            case HANDLE_BOTTOM:
                b = clamp(b + dy, t + MIN_FRACTION, 1f);
                break;
            default:
                break;
        }
        return new Rect(l, t, r, b);
    }

    /**
     * Phóng to / thu nhỏ khung cắt quanh chính tâm của nó (dùng cho cử chỉ chụm 2 ngón).
     */
    public static Rect scaleAroundCenter(Rect current, float scaleFactor) {
        if (current == null || scaleFactor <= 0f) return current;
        float cx = (current.left + current.right) / 2f;
        float cy = (current.top + current.bottom) / 2f;
        float newW = clamp(current.width() * scaleFactor, MIN_FRACTION, 1f);
        float newH = clamp(current.height() * scaleFactor, MIN_FRACTION, 1f);

        float l = cx - newW / 2f;
        float r = cx + newW / 2f;
        if (l < 0f) {
            r -= l;
            l = 0f;
        } else if (r > 1f) {
            l -= (r - 1f);
            r = 1f;
        }

        float t = cy - newH / 2f;
        float b = cy + newH / 2f;
        if (t < 0f) {
            b -= t;
            t = 0f;
        } else if (b > 1f) {
            t -= (b - 1f);
            b = 1f;
        }
        return sanitize(l, t, r, b);
    }

    /**
     * Tạo khung cắt căn giữa theo tỷ lệ khung hình {@code targetAspect = width / height}
     * (tính theo pixel thực của ảnh {@code imageWidth x imageHeight}), chiếm khoảng 86% cạnh giới hạn.
     */
    public static Rect centeredAspectRect(int imageWidth, int imageHeight, float targetAspect) {
        if (imageWidth <= 0 || imageHeight <= 0 || targetAspect <= 0f) {
            return defaultGalleryRect();
        }
        float maxW = imageWidth * 0.86f;
        float maxH = imageHeight * 0.86f;
        float boxW;
        float boxH;
        if (maxW / maxH > targetAspect) {
            boxH = maxH;
            boxW = boxH * targetAspect;
        } else {
            boxW = maxW;
            boxH = boxW / targetAspect;
        }
        float fracW = boxW / imageWidth;
        float fracH = boxH / imageHeight;
        float l = (1f - fracW) / 2f;
        float t = (1f - fracH) / 2f;
        return sanitize(l, t, l + fracW, t + fracH);
    }

    /**
     * Xoay khung cắt 90 độ theo chiều kim đồng hồ khi người dùng xoay ảnh 90°.
     * Điểm (x, y) trên ảnh cũ tương ứng (1 - y, x) trên ảnh sau xoay.
     */
    public static Rect rotate90Clockwise(Rect current) {
        if (current == null) return defaultGalleryRect();
        return sanitize(
                1f - current.bottom,
                current.left,
                1f - current.top,
                current.right
        );
    }

    /**
     * Quy đổi khung chuẩn hoá [0..1] sang toạ độ pixel {x0, y0, x1, y1} trên bitmap.
     */
    public static int[] toPixelBounds(Rect rect, int imageWidth, int imageHeight) {
        if (rect == null || imageWidth <= 0 || imageHeight <= 0) {
            return new int[]{0, 0, Math.max(1, imageWidth), Math.max(1, imageHeight)};
        }
        int x0 = clampInt(Math.round(rect.left * imageWidth), 0, Math.max(0, imageWidth - 1));
        int y0 = clampInt(Math.round(rect.top * imageHeight), 0, Math.max(0, imageHeight - 1));
        int x1 = clampInt(Math.round(rect.right * imageWidth), x0 + 1, imageWidth);
        int y1 = clampInt(Math.round(rect.bottom * imageHeight), y0 + 1, imageHeight);
        return new int[]{x0, y0, x1, y1};
    }

    /**
     * Quy đổi vùng khung ngắm camera (từ {@link ScanImage#cropBounds}) thành khung chuẩn hoá [0..1].
     */
    public static Rect fromPixelBounds(int[] bounds, int imageWidth, int imageHeight) {
        if (bounds == null || bounds.length != 4 || imageWidth <= 0 || imageHeight <= 0) {
            return defaultGalleryRect();
        }
        return sanitize(
                (float) bounds[0] / imageWidth,
                (float) bounds[1] / imageHeight,
                (float) bounds[2] / imageWidth,
                (float) bounds[3] / imageHeight
        );
    }

    private static float clamp01(float value) {
        return clamp(value, 0f, 1f);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }
}
