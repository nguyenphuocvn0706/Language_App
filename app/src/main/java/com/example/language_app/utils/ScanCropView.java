package com.example.language_app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * View cắt &amp; điều chỉnh vùng ảnh tự do cho màn quét văn bản và nhận diện đồ vật:
 * <ul>
 *     <li>Kéo 4 góc hoặc 4 cạnh để thay đổi kích thước khung cắt.</li>
 *     <li>Kéo bên trong để di chuyển khung cắt.</li>
 *     <li>Chụm / tách 2 ngón để phóng to hoặc thu nhỏ khung quanh tâm.</li>
 * </ul>
 */
public class ScanCropView extends View {

    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint scrimPaint = new Paint();
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeHandlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF imageBounds = new RectF();
    private final RectF cropBounds = new RectF();
    private final ScaleGestureDetector scaleDetector;

    private final float density;
    private final float viewPaddingPx;
    private final float cornerHitRadiusPx;
    private final float edgeHitRadiusPx;
    private final float cornerArmPx;
    private final float edgeBarHalfPx;

    private Bitmap bitmap;
    private CropRectMath.Rect normalizedCrop = CropRectMath.defaultGalleryRect();
    private int activeHandle = CropRectMath.HANDLE_NONE;
    private float lastTouchX;
    private float lastTouchY;
    private boolean scaling;

    public ScanCropView(Context context) {
        this(context, null);
    }

    public ScanCropView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        viewPaddingPx = 20f * density;
        cornerHitRadiusPx = 28f * density;
        edgeHitRadiusPx = 24f * density;
        cornerArmPx = 20f * density;
        edgeBarHalfPx = 10f * density;

        scrimPaint.setColor(Color.argb(155, 20, 41, 31));
        scrimPaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.5f * density);

        gridPaint.setColor(Color.argb(110, 255, 255, 255));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * density);

        handlePaint.setColor(Color.WHITE);
        handlePaint.setStyle(Paint.Style.STROKE);
        handlePaint.setStrokeWidth(3.5f * density);
        handlePaint.setStrokeCap(Paint.Cap.ROUND);

        activeHandlePaint.setColor(Color.parseColor("#8CE0B0"));
        activeHandlePaint.setStyle(Paint.Style.STROKE);
        activeHandlePaint.setStrokeWidth(4f * density);
        activeHandlePaint.setStrokeCap(Paint.Cap.ROUND);

        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScaleBegin(ScaleGestureDetector detector) {
                        scaling = true;
                        activeHandle = CropRectMath.HANDLE_NONE;
                        return true;
                    }

                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        normalizedCrop = CropRectMath.scaleAroundCenter(
                                normalizedCrop, detector.getScaleFactor());
                        updateCropBounds();
                        invalidate();
                        return true;
                    }

                    @Override
                    public void onScaleEnd(ScaleGestureDetector detector) {
                        scaling = false;
                    }
                });
    }

    public void setImage(Bitmap image, @Nullable CropRectMath.Rect initialCrop) {
        bitmap = image;
        normalizedCrop = initialCrop != null ? initialCrop : CropRectMath.defaultGalleryRect();
        computeImageBounds();
        updateCropBounds();
        invalidate();
    }

    @Nullable
    public Bitmap getImage() {
        return bitmap;
    }

    public CropRectMath.Rect getCropRect() {
        return normalizedCrop;
    }

    public void setCropRect(CropRectMath.Rect rect) {
        if (rect == null) return;
        normalizedCrop = CropRectMath.sanitize(rect.left, rect.top, rect.right, rect.bottom);
        updateCropBounds();
        invalidate();
    }

    public void resetToFull() {
        setCropRect(CropRectMath.fullRect());
    }

    public void applyAspectRatio(float targetAspect) {
        if (bitmap == null || bitmap.isRecycled()) return;
        setCropRect(CropRectMath.centeredAspectRect(
                bitmap.getWidth(), bitmap.getHeight(), targetAspect));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        computeImageBounds();
        updateCropBounds();
    }

    private void computeImageBounds() {
        if (bitmap == null || bitmap.isRecycled() || getWidth() <= 0 || getHeight() <= 0) {
            imageBounds.setEmpty();
            return;
        }
        float availW = Math.max(1f, getWidth() - 2f * viewPaddingPx);
        float availH = Math.max(1f, getHeight() - 2f * viewPaddingPx);
        float scale = Math.min(availW / bitmap.getWidth(), availH / bitmap.getHeight());
        float drawW = bitmap.getWidth() * scale;
        float drawH = bitmap.getHeight() * scale;
        float left = (getWidth() - drawW) / 2f;
        float top = (getHeight() - drawH) / 2f;
        imageBounds.set(left, top, left + drawW, top + drawH);
    }

    private void updateCropBounds() {
        if (imageBounds.isEmpty() || normalizedCrop == null) {
            cropBounds.setEmpty();
            return;
        }
        cropBounds.set(
                imageBounds.left + normalizedCrop.left * imageBounds.width(),
                imageBounds.top + normalizedCrop.top * imageBounds.height(),
                imageBounds.left + normalizedCrop.right * imageBounds.width(),
                imageBounds.top + normalizedCrop.bottom * imageBounds.height()
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(28, 46, 39));
        if (bitmap == null || bitmap.isRecycled() || imageBounds.isEmpty()) return;

        canvas.drawBitmap(bitmap, null, imageBounds, imagePaint);

        if (cropBounds.isEmpty()) return;

        // Phủ mờ 4 vùng xung quanh khung cắt.
        canvas.drawRect(imageBounds.left, imageBounds.top, imageBounds.right, cropBounds.top, scrimPaint);
        canvas.drawRect(imageBounds.left, cropBounds.bottom, imageBounds.right, imageBounds.bottom, scrimPaint);
        canvas.drawRect(imageBounds.left, cropBounds.top, cropBounds.left, cropBounds.bottom, scrimPaint);
        canvas.drawRect(cropBounds.right, cropBounds.top, imageBounds.right, cropBounds.bottom, scrimPaint);

        // Lưới 3x3 hỗ trợ căn thẳng dòng chữ / đồ vật.
        float thirdW = cropBounds.width() / 3f;
        float thirdH = cropBounds.height() / 3f;
        canvas.drawLine(cropBounds.left + thirdW, cropBounds.top,
                cropBounds.left + thirdW, cropBounds.bottom, gridPaint);
        canvas.drawLine(cropBounds.left + 2f * thirdW, cropBounds.top,
                cropBounds.left + 2f * thirdW, cropBounds.bottom, gridPaint);
        canvas.drawLine(cropBounds.left, cropBounds.top + thirdH,
                cropBounds.right, cropBounds.top + thirdH, gridPaint);
        canvas.drawLine(cropBounds.left, cropBounds.top + 2f * thirdH,
                cropBounds.right, cropBounds.top + 2f * thirdH, gridPaint);

        canvas.drawRect(cropBounds, borderPaint);

        // 4 tay nắm góc hình chữ L.
        float arm = Math.min(cornerArmPx, Math.min(cropBounds.width(), cropBounds.height()) * 0.35f);
        drawCorner(canvas, cropBounds.left, cropBounds.top, arm, arm,
                activeHandle == CropRectMath.HANDLE_TOP_LEFT);
        drawCorner(canvas, cropBounds.right, cropBounds.top, -arm, arm,
                activeHandle == CropRectMath.HANDLE_TOP_RIGHT);
        drawCorner(canvas, cropBounds.left, cropBounds.bottom, arm, -arm,
                activeHandle == CropRectMath.HANDLE_BOTTOM_LEFT);
        drawCorner(canvas, cropBounds.right, cropBounds.bottom, -arm, -arm,
                activeHandle == CropRectMath.HANDLE_BOTTOM_RIGHT);

        // 4 vạch kéo giữa cạnh.
        float cx = cropBounds.centerX();
        float cy = cropBounds.centerY();
        float bar = Math.min(edgeBarHalfPx, Math.min(cropBounds.width(), cropBounds.height()) * 0.2f);
        canvas.drawLine(cx - bar, cropBounds.top, cx + bar, cropBounds.top,
                activeHandle == CropRectMath.HANDLE_TOP ? activeHandlePaint : handlePaint);
        canvas.drawLine(cx - bar, cropBounds.bottom, cx + bar, cropBounds.bottom,
                activeHandle == CropRectMath.HANDLE_BOTTOM ? activeHandlePaint : handlePaint);
        canvas.drawLine(cropBounds.left, cy - bar, cropBounds.left, cy + bar,
                activeHandle == CropRectMath.HANDLE_LEFT ? activeHandlePaint : handlePaint);
        canvas.drawLine(cropBounds.right, cy - bar, cropBounds.right, cy + bar,
                activeHandle == CropRectMath.HANDLE_RIGHT ? activeHandlePaint : handlePaint);
    }

    private void drawCorner(Canvas canvas, float x, float y, float dx, float dy, boolean active) {
        Paint paint = active ? activeHandlePaint : handlePaint;
        canvas.drawLine(x, y, x + dx, y, paint);
        canvas.drawLine(x, y, x, y + dy, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null || bitmap.isRecycled() || imageBounds.isEmpty()) return false;

        scaleDetector.onTouchEvent(event);
        if (scaling || event.getPointerCount() > 1) {
            return true;
        }

        int action = event.getActionMasked();
        float x = event.getX();
        float y = event.getY();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                activeHandle = detectHandle(x, y);
                lastTouchX = x;
                lastTouchY = y;
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (activeHandle != CropRectMath.HANDLE_NONE) {
                    float dx = (x - lastTouchX) / imageBounds.width();
                    float dy = (y - lastTouchY) / imageBounds.height();
                    normalizedCrop = CropRectMath.applyDrag(normalizedCrop, activeHandle, dx, dy);
                    updateCropBounds();
                    invalidate();
                }
                lastTouchX = x;
                lastTouchY = y;
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activeHandle = CropRectMath.HANDLE_NONE;
                invalidate();
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    private int detectHandle(float x, float y) {
        int bestCorner = CropRectMath.HANDLE_NONE;
        float bestDist = cornerHitRadiusPx;

        float dTL = distance(x, y, cropBounds.left, cropBounds.top);
        if (dTL < bestDist) {
            bestDist = dTL;
            bestCorner = CropRectMath.HANDLE_TOP_LEFT;
        }
        float dTR = distance(x, y, cropBounds.right, cropBounds.top);
        if (dTR < bestDist) {
            bestDist = dTR;
            bestCorner = CropRectMath.HANDLE_TOP_RIGHT;
        }
        float dBL = distance(x, y, cropBounds.left, cropBounds.bottom);
        if (dBL < bestDist) {
            bestDist = dBL;
            bestCorner = CropRectMath.HANDLE_BOTTOM_LEFT;
        }
        float dBR = distance(x, y, cropBounds.right, cropBounds.bottom);
        if (dBR < bestDist) {
            bestCorner = CropRectMath.HANDLE_BOTTOM_RIGHT;
        }
        if (bestCorner != CropRectMath.HANDLE_NONE) {
            return bestCorner;
        }

        if (y >= cropBounds.top - edgeHitRadiusPx && y <= cropBounds.bottom + edgeHitRadiusPx) {
            if (Math.abs(x - cropBounds.left) <= edgeHitRadiusPx) return CropRectMath.HANDLE_LEFT;
            if (Math.abs(x - cropBounds.right) <= edgeHitRadiusPx) return CropRectMath.HANDLE_RIGHT;
        }
        if (x >= cropBounds.left - edgeHitRadiusPx && x <= cropBounds.right + edgeHitRadiusPx) {
            if (Math.abs(y - cropBounds.top) <= edgeHitRadiusPx) return CropRectMath.HANDLE_TOP;
            if (Math.abs(y - cropBounds.bottom) <= edgeHitRadiusPx) return CropRectMath.HANDLE_BOTTOM;
        }

        if (cropBounds.contains(x, y)) {
            return CropRectMath.HANDLE_MOVE;
        }
        return CropRectMath.HANDLE_NONE;
    }

    private static float distance(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2;
        float dy = y1 - y2;
        return (float) Math.hypot(dx, dy);
    }
}
