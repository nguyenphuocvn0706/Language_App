package com.example.language_app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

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

    private ScanImage() {
    }

    /**
     * @param location đường dẫn tệp tuyệt đối, hoặc URI {@code content://} / {@code file://}
     */
    public static Bitmap decode(Context context, String location) throws IOException {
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

        return rotate(bitmap, orientation);
    }

    private static InputStream open(Context context, String location) throws IOException {
        if (location.startsWith("content:") || location.startsWith("file:")) {
            InputStream stream = context.getContentResolver().openInputStream(Uri.parse(location));
            if (stream == null) throw new IOException("Không mở được ảnh.");
            return stream;
        }
        return new java.io.FileInputStream(location);
    }

    private static int sampleSize(int width, int height) {
        int sample = 1;
        int longest = Math.max(width, height);
        while (longest / (sample * 2) >= MAX_SIDE) {
            sample *= 2;
        }
        return sample;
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
}
