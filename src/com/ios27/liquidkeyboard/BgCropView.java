package com.ios27.liquidkeyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/**
 * Interactive pinch-to-zoom & pan cropper matched to the keyboard aspect ratio (~2.25:1).
 * Shows a dark translucent mask outside the rounded keyboard frame, rule-of-thirds guides inside,
 * and exports a crisp cropped Bitmap of the exact selected region.
 */
public class BgCropView extends View {

    private static final float CROP_ASPECT = 2.25f; // Matches typical keyboard width / height

    private Bitmap sourceBitmap;
    private final Matrix imgMatrix = new Matrix();
    private final float[] matrixVals = new float[9];
    private final RectF cropRect = new RectF();
    private final Path cropPath = new Path();
    private final Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float minScale = 1f;
    private float maxScale = 4.5f;
    private float lastTouchX, lastTouchY;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;
    private boolean isDragging = false;
    private final ScaleGestureDetector scaleDetector;
    private OnScaleChangeListener scaleListener;

    public interface OnScaleChangeListener {
        void onScaleChanged(float progress01);
    }

    public BgCropView(Context context) {
        super(context);
        maskPaint.setColor(Color.parseColor("#B8000000"));
        maskPaint.setStyle(Paint.Style.FILL);

        framePaint.setColor(Color.WHITE);
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setStrokeWidth(dp(2.0f));

        gridPaint.setColor(Color.parseColor("#48FFFFFF"));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dp(0.8f));

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                if (sourceBitmap == null) return false;
                float curScale = getCurrentScale();
                float factor = detector.getScaleFactor();
                float targetScale = Math.max(minScale, Math.min(maxScale, curScale * factor));
                float applied = targetScale / Math.max(1e-5f, curScale);
                imgMatrix.postScale(applied, applied, detector.getFocusX(), detector.getFocusY());
                constrainToCropRect();
                notifyScaleListener();
                invalidate();
                return true;
            }
        });
    }

    public void setOnScaleChangeListener(OnScaleChangeListener listener) {
        this.scaleListener = listener;
    }

    public void setBitmap(Bitmap bmp) {
        this.sourceBitmap = bmp;
        if (getWidth() > 0 && getHeight() > 0) {
            setupInitialFit();
        }
        invalidate();
    }

    public void setZoomProgress(float progress01) {
        if (sourceBitmap == null || cropRect.isEmpty()) return;
        float clamped = Math.max(0f, Math.min(1f, progress01));
        float targetScale = minScale + (maxScale - minScale) * clamped;
        float curScale = getCurrentScale();
        if (curScale <= 0f) return;
        float factor = targetScale / curScale;
        imgMatrix.postScale(factor, factor, cropRect.centerX(), cropRect.centerY());
        constrainToCropRect();
        invalidate();
    }

    private float getCurrentScale() {
        imgMatrix.getValues(matrixVals);
        return matrixVals[Matrix.MSCALE_X];
    }

    private void notifyScaleListener() {
        if (scaleListener != null && maxScale > minScale) {
            float p = (getCurrentScale() - minScale) / (maxScale - minScale);
            scaleListener.onScaleChanged(Math.max(0f, Math.min(1f, p)));
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float padH = dp(16f);
        float availW = Math.max(dp(120f), w - padH * 2f);
        float availH = Math.max(dp(80f), h - dp(24f));
        float cw = availW;
        float ch = cw / CROP_ASPECT;
        if (ch > availH) {
            ch = availH;
            cw = ch * CROP_ASPECT;
        }
        float left = (w - cw) * 0.5f;
        float top = (h - ch) * 0.5f;
        cropRect.set(left, top, left + cw, top + ch);
        setupInitialFit();
    }

    private void setupInitialFit() {
        if (sourceBitmap == null || cropRect.isEmpty()) return;
        float bw = sourceBitmap.getWidth();
        float bh = sourceBitmap.getHeight();
        if (bw <= 0 || bh <= 0) return;

        minScale = Math.max(cropRect.width() / bw, cropRect.height() / bh);
        maxScale = minScale * 4.0f;

        imgMatrix.reset();
        imgMatrix.postScale(minScale, minScale);
        float dx = cropRect.centerX() - (bw * minScale) * 0.5f;
        float dy = cropRect.centerY() - (bh * minScale) * 0.5f;
        imgMatrix.postTranslate(dx, dy);
        constrainToCropRect();
        notifyScaleListener();
    }

    private void constrainToCropRect() {
        if (sourceBitmap == null || cropRect.isEmpty()) return;
        imgMatrix.getValues(matrixVals);
        float scale = matrixVals[Matrix.MSCALE_X];
        if (scale < minScale) {
            float fix = minScale / Math.max(1e-5f, scale);
            imgMatrix.postScale(fix, fix, cropRect.centerX(), cropRect.centerY());
            imgMatrix.getValues(matrixVals);
            scale = matrixVals[Matrix.MSCALE_X];
        }
        float transX = matrixVals[Matrix.MTRANS_X];
        float transY = matrixVals[Matrix.MTRANS_Y];
        float scaledW = sourceBitmap.getWidth() * scale;
        float scaledH = sourceBitmap.getHeight() * scale;

        float dx = 0f, dy = 0f;
        if (transX > cropRect.left) dx = cropRect.left - transX;
        else if (transX + scaledW < cropRect.right) dx = cropRect.right - (transX + scaledW);

        if (transY > cropRect.top) dy = cropRect.top - transY;
        else if (transY + scaledH < cropRect.bottom) dy = cropRect.bottom - (transY + scaledH);

        if (dx != 0f || dy != 0f) {
            imgMatrix.postTranslate(dx, dy);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (sourceBitmap == null) return false;
        scaleDetector.onTouchEvent(ev);
        int action = ev.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = ev.getX();
                lastTouchY = ev.getY();
                activePointerId = ev.getPointerId(0);
                isDragging = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!scaleDetector.isInProgress() && isDragging) {
                    int idx = ev.findPointerIndex(activePointerId);
                    if (idx >= 0) {
                        float x = ev.getX(idx);
                        float y = ev.getY(idx);
                        imgMatrix.postTranslate(x - lastTouchX, y - lastTouchY);
                        constrainToCropRect();
                        lastTouchX = x;
                        lastTouchY = y;
                        invalidate();
                    }
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                int pIdx = ev.getActionIndex();
                if (ev.getPointerId(pIdx) == activePointerId) {
                    int newIdx = (pIdx == 0) ? 1 : 0;
                    if (newIdx < ev.getPointerCount()) {
                        lastTouchX = ev.getX(newIdx);
                        lastTouchY = ev.getY(newIdx);
                        activePointerId = ev.getPointerId(newIdx);
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                isDragging = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.parseColor("#0C0E14"));
        if (sourceBitmap == null || sourceBitmap.isRecycled()) return;

        canvas.drawBitmap(sourceBitmap, imgMatrix, imgPaint);

        if (cropRect.isEmpty()) return;
        float corner = dp(16f);

        // Dark vignette mask outside the rounded keyboard crop frame
        canvas.save();
        cropPath.reset();
        cropPath.addRoundRect(cropRect, corner, corner, Path.Direction.CW);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            canvas.clipOutPath(cropPath);
        } else {
            canvas.clipPath(cropPath, android.graphics.Region.Op.DIFFERENCE);
        }
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), maskPaint);
        canvas.restore();

        // Subtle rule-of-thirds grid inside crop area
        float thirdW = cropRect.width() / 3f;
        float thirdH = cropRect.height() / 3f;
        canvas.drawLine(cropRect.left + thirdW, cropRect.top, cropRect.left + thirdW, cropRect.bottom, gridPaint);
        canvas.drawLine(cropRect.left + thirdW * 2f, cropRect.top, cropRect.left + thirdW * 2f, cropRect.bottom, gridPaint);
        canvas.drawLine(cropRect.left, cropRect.top + thirdH, cropRect.right, cropRect.top + thirdH, gridPaint);
        canvas.drawLine(cropRect.left, cropRect.top + thirdH * 2f, cropRect.right, cropRect.top + thirdH * 2f, gridPaint);

        // Crisp rounded keyboard frame border
        canvas.drawRoundRect(cropRect, corner, corner, framePaint);
    }

    /**
     * Exports the exact cropped bitmap corresponding to the visible keyboard cropRect.
     */
    public Bitmap exportCroppedBitmap(int targetWidth) {
        if (sourceBitmap == null || sourceBitmap.isRecycled() || cropRect.isEmpty()) return null;
        int outW = Math.max(320, targetWidth);
        int outH = Math.max(160, Math.round(outW / CROP_ASPECT));

        Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Matrix exportMatrix = new Matrix(imgMatrix);
        exportMatrix.postTranslate(-cropRect.left, -cropRect.top);
        float scaleToOut = outW / cropRect.width();
        exportMatrix.postScale(scaleToOut, scaleToOut);
        c.drawBitmap(sourceBitmap, exportMatrix, imgPaint);
        return out;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
