package com.example.language_app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Đọc ảnh chụp/chọn từ thư viện về {@link Bitmap} đủ nhỏ để nhận diện chữ.
 *
 * <p>Ảnh từ máy ảnh thường rất lớn và có hướng xoay trong EXIF, nên phải downsample
 * (tránh OOM) rồi xoay lại theo EXIF trước khi đưa vào ML Kit — nếu không chữ sẽ nằm ngang.
 */
public final class ScanImage {

    /** Độ dài cạnh lớn nhất sau khi thu nhỏ: đủ nét cho OCR, vẫn an toàn bộ nhớ. */
    private static final int MAX_SIDE = 2048;

    /**
     * Vùng ảnh người dùng đã đặt trong khung ngắm, tính bằng pixel của {@code PreviewView}.
     *
     * <p>Ảnh chụp có kích thước và hướng khác preview, nên phải quy đổi vùng này sang toạ độ
     * ảnh trước khi cắt. Preview hiển thị theo kiểu {@code fillCenter}, tức ảnh được phóng
     * đều để phủ kín view rồi cắt phần thừa ở giữa.
     */
    public static final class Crop {
        public final float left;
        public final float top;
        public final float right;
        public final float bottom;
        public final float previewWidth;
        public final float previewHeight;
        /** Camera trước: preview bị lật ngang còn ảnh chụp thì không. */
        public final boolean mirrored;

        public Crop(float left, float top, float right, float bottom,
                    float previewWidth, float previewHeight, boolean mirrored) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.previewWidth = previewWidth;
            this.previewHeight = previewHeight;
            this.mirrored = mirrored;
        }
    }

    private ScanImage() {
    }

    /**
     * @param location đường dẫn tệp tuyệt đối, hoặc URI {@code content://} / {@code file://}
     */
    public static Bitmap decode(Context context, String location) throws IOException {
        return decode(context, location, null);
    }

    /**
     * Đọc ảnh, xoay theo EXIF rồi cắt đúng vùng khung ngắm (nếu có).
     *
     * @param crop vùng khung ngắm trong preview, hoặc {@code null} để giữ nguyên ảnh
     */
    public static Bitmap decode(Context context, String location, Crop crop) throws IOException {
        if (location == null || location.isEmpty()) {
            throw new IOException("Không có ảnh để đọc.");
        }

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream stream = open(context, location)) {
            BitmapFactory.decodeStream(stream, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Không đọc được ảnh.");
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight);
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;

        Bitmap bitmap;
        try (InputStream stream = open(context, location)) {
            bitmap = BitmapFactory.decodeStream(stream, null, options);
        }
        if (bitmap == null) {
            throw new IOException("Không đọc được ảnh.");
        }

        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream stream = open(context, location)) {
            orientation = new ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException ignored) {
            // Không có EXIF (ví dụ ảnh PNG từ thư viện) thì giữ nguyên hướng.
        }

        Bitmap upright = rotate(bitmap, orientation);
        return crop == null ? upright : crop(upright, crop);
    }

    private static InputStream open(Context context, String location) throws IOException {
        if (location.startsWith("content:") || location.startsWith("file:")) {
            InputStream stream = context.getContentResolver().openInputStream(Uri.parse(location));
            if (stream == null) throw new IOException("Không mở được ảnh.");
            return stream;
        }
        return new java.io.FileInputStream(location);
    }

    /**
     * Chọn {@code inSampleSize} (luỹ thừa 2) sao cho cạnh dài sau khi giải mã không vượt
     * {@link #MAX_SIDE}. Điều kiện dùng {@code >} chứ không phải {@code >=} để ảnh 2049 px
     * cũng được thu nhỏ, tránh trường hợp cạnh dài vẫn hơn 2048 px.
     */
    static int sampleSize(int width, int height) {
        int longest = Math.max(width, height);
        int sample = 1;
        while (longest > MAX_SIDE * sample) {
            sample *= 2;
        }
        return sample;
    }

    /**
     * Cắt phần ảnh nằm trong khung ngắm. Toạ độ khung được đo trên preview, nên trước hết
     * quy đổi theo cách preview đang phủ ảnh ({@code fillCenter}), sau đó lật ngang nếu là
     * camera trước.
     */
    private static Bitmap crop(Bitmap bitmap, Crop crop) {
        int[] bounds = cropBounds(bitmap.getWidth(), bitmap.getHeight(), crop);
        // Khung quá nhỏ hoặc nằm ngoài ảnh thì giữ nguyên ảnh gốc để OCR vẫn có dữ liệu.
        if (bounds == null) {
            return bitmap;
        }

        Bitmap cropped = Bitmap.createBitmap(
                bitmap, bounds[0], bounds[1], bounds[2] - bounds[0], bounds[3] - bounds[1]);
        if (cropped != bitmap) bitmap.recycle();
        return cropped;
    }

    /**
     * Quy đổi khung ngắm trên preview sang toạ độ pixel của ảnh đã xoay.
     *
     * @return {@code [left, top, right, bottom]} trong ảnh, hoặc {@code null} nếu không cắt
     */
    public static int[] cropBounds(int imageWidth, int imageHeight, Crop crop) {
        if (imageWidth <= 0 || imageHeight <= 0
                || crop.previewWidth <= 0 || crop.previewHeight <= 0) {
            return null;
        }

        // fillCenter: phóng ảnh đều nhau đến khi phủ kín preview, phần thừa bị cắt ở giữa.
        float scale = Math.max(
                crop.previewWidth / imageWidth, crop.previewHeight / imageHeight);
        float offsetX = (imageWidth * scale - crop.previewWidth) / 2f;
        float offsetY = (imageHeight * scale - crop.previewHeight) / 2f;

        float left = crop.left;
        float right = crop.right;
        if (crop.mirrored) {
            left = crop.previewWidth - crop.right;
            right = crop.previewWidth - crop.left;
        }

        int x0 = clamp(Math.round((left + offsetX) / scale), 0, imageWidth - 1);
        int x1 = clamp(Math.round((right + offsetX) / scale), x0 + 1, imageWidth);
        int y0 = clamp(Math.round((crop.top + offsetY) / scale), 0, imageHeight - 1);
        int y1 = clamp(Math.round((crop.bottom + offsetY) / scale), y0 + 1, imageHeight);

        if (x1 - x0 < 16 || y1 - y0 < 16) {
            return null;
        }
        return new int[]{x0, y0, x1, y1};
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static Bitmap rotate(Bitmap bitmap, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.postScale(1, -1);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.postRotate(90);
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.postRotate(270);
                matrix.postScale(-1, 1);
                break;
            default:
                return bitmap;
        }

        Bitmap rotated = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) bitmap.recycle();
        return rotated;
    }

    /**
     * Đọc toàn bộ ảnh (đã downsample và xoay EXIF) mà chưa cắt khung ngắm, kèm lật ngang
     * nếu là ảnh camera trước để người dùng tự chỉnh vùng cắt.
     */
    public static Bitmap decodeForCrop(Context context, String location, boolean mirrored)
            throws IOException {
        Bitmap bitmap = decode(context, location, null);
        if (!mirrored) return bitmap;
        Matrix matrix = new Matrix();
        matrix.postScale(-1f, 1f);
        Bitmap flipped = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (flipped != bitmap) bitmap.recycle();
        return flipped;
    }

    /**
     * Xoay bitmap 90 độ theo chiều kim đồng hồ và trả về ảnh mới (không tự recycle ảnh gốc).
     */
    public static Bitmap rotate90(Bitmap source) {
        if (source == null || source.isRecycled()) return source;
        Matrix matrix = new Matrix();
        matrix.postRotate(90f);
        return Bitmap.createBitmap(
                source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }

    /**
     * Cắt bitmap theo khung chuẩn hoá {@link CropRectMath.Rect} và trả về bitmap mới.
     */
    public static Bitmap cropNormalized(Bitmap source, CropRectMath.Rect rect) {
        if (source == null || source.isRecycled()) return source;
        int[] bounds = CropRectMath.toPixelBounds(rect, source.getWidth(), source.getHeight());
        return Bitmap.createBitmap(
                source,
                bounds[0],
                bounds[1],
                bounds[2] - bounds[0],
                bounds[3] - bounds[1]);
    }

    /**
     * Thu nhỏ ảnh sao cho cạnh lớn nhất không vượt {@code maxSide} và nén sang JPEG để gửi lên
     * Gemini Vision nhanh gọn mà vẫn giữ đủ chi tiết đồ vật. Không làm hỏng {@code source}.
     */
    public static byte[] encodeJpeg(Bitmap source, int maxSide, int quality) {
        if (source == null || source.isRecycled()) return new byte[0];
        int width = source.getWidth();
        int height = source.getHeight();
        int longest = Math.max(width, height);
        Bitmap target = source;
        boolean scaled = false;
        if (maxSide > 0 && longest > maxSide) {
            float scale = (float) maxSide / longest;
            int targetW = Math.max(1, Math.round(width * scale));
            int targetH = Math.max(1, Math.round(height * scale));
            target = Bitmap.createScaledBitmap(source, targetW, targetH, true);
            scaled = target != source;
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            target.compress(Bitmap.CompressFormat.JPEG, clamp(quality, 50, 95), out);
            return out.toByteArray();
        } finally {
            if (scaled && !target.isRecycled()) {
                target.recycle();
            }
        }
    }
}
