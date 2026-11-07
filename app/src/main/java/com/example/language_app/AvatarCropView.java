package com.example.language_app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public class AvatarCropView extends View {
    interface ZoomListener {
        void onZoomChanged(float zoom);
    }

    private Bitmap bitmap;
    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private final ScaleGestureDetector scaleDetector;
    private float zoom = 1f;
    private float offsetX;
    private float offsetY;
    private float lastX;
    private float lastY;
    private ZoomListener zoomListener;

    public AvatarCropView(Context context, AttributeSet attrs) {
        super(context, attrs);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f * getResources().getDisplayMetrics().density);
        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        setZoom(zoom * detector.getScaleFactor());
                        if (zoomListener != null) zoomListener.onZoomChanged(zoom);
                        return true;
                    }
                });
    }

    void setImage(Bitmap image) {
        bitmap = image;
        zoom = 1f;
        offsetX = 0f;
        offsetY = 0f;
        invalidate();
    }

    void setZoomListener(ZoomListener listener) {
        zoomListener = listener;
    }

    void setZoom(float value) {
        zoom = Math.max(1f, Math.min(3f, value));
        clampOffset();
        invalidate();
    }

    private RectF viewport() {
        float inset = 16f * getResources().getDisplayMetrics().density;
        float side = Math.max(1f, Math.min(getWidth(), getHeight()) - 2f * inset);
        float left = (getWidth() - side) / 2f;
        float top = (getHeight() - side) / 2f;
        return new RectF(left, top, left + side, top + side);
    }

    private float baseScale(RectF box) {
        if (bitmap == null) return 1f;
        return Math.max(box.width() / bitmap.getWidth(), box.height() / bitmap.getHeight());
    }

    private void clampOffset() {
        if (bitmap == null || getWidth() == 0 || getHeight() == 0) return;
        RectF box = viewport();
        float scale = baseScale(box) * zoom;
        float limitX = Math.max(0f, (bitmap.getWidth() * scale - box.width()) / 2f);
        float limitY = Math.max(0f, (bitmap.getHeight() * scale - box.height()) / 2f);
        offsetX = Math.max(-limitX, Math.min(limitX, offsetX));
        offsetY = Math.max(-limitY, Math.min(limitY, offsetY));
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        clampOffset();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(28, 46, 39));
        if (bitmap == null) return;
        RectF box = viewport();
        float scale = baseScale(box) * zoom;
        matrix.reset();
        matrix.setScale(scale, scale);
        matrix.postTranslate(box.centerX() - bitmap.getWidth() * scale / 2f + offsetX,
                box.centerY() - bitmap.getHeight() * scale / 2f + offsetY);

        Path circle = new Path();
        circle.addCircle(box.centerX(), box.centerY(), box.width() / 2f, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(circle);
        canvas.drawBitmap(bitmap, matrix, imagePaint);
        canvas.restore();
        canvas.drawCircle(box.centerX(), box.centerY(), box.width() / 2f, borderPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) return false;
        scaleDetector.onTouchEvent(event);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            lastX = centerX(event);
            lastY = centerY(event);
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            float x = centerX(event);
            float y = centerY(event);
            offsetX += x - lastX;
            offsetY += y - lastY;
            lastX = x;
            lastY = y;
            clampOffset();
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_POINTER_UP) {
            int remaining = event.getActionIndex() == 0 ? 1 : 0;
            if (remaining < event.getPointerCount()) {
                lastX = event.getX(remaining);
                lastY = event.getY(remaining);
            }
            return true;
        }
        return true;
    }

    private float centerX(MotionEvent event) {
        float sum = 0f;
        for (int i = 0; i < event.getPointerCount(); i++) sum += event.getX(i);
        return sum / event.getPointerCount();
    }

    private float centerY(MotionEvent event) {
        float sum = 0f;
        for (int i = 0; i < event.getPointerCount(); i++) sum += event.getY(i);
        return sum / event.getPointerCount();
    }

    Bitmap crop() {
        if (bitmap == null || getWidth() == 0 || getHeight() == 0) return null;
        RectF box = viewport();
        int size = 512;
        float outputScale = size / box.width();
        float scale = baseScale(box) * zoom;
        Matrix outputMatrix = new Matrix();
        outputMatrix.setScale(scale * outputScale, scale * outputScale);
        outputMatrix.postTranslate(
                (box.width() / 2f - bitmap.getWidth() * scale / 2f + offsetX) * outputScale,
                (box.height() / 2f - bitmap.getHeight() * scale / 2f + offsetY) * outputScale);
        Bitmap result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas output = new Canvas(result);
        output.drawBitmap(bitmap, outputMatrix, imagePaint);
        return result;
    }
}
