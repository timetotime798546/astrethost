package com.smartshop.stockmanager.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class SquareCropView extends View {

    private Bitmap sourceBitmap;
    private float baseScale = 1f;
    private float userZoom = 1f;
    private float offsetX = 0f;
    private float offsetY = 0f;
    private float lastTouchX;
    private float lastTouchY;

    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint();

    public SquareCropView(Context context) {
        super(context);
        init();
    }

    public SquareCropView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        borderPaint.setColor(Color.parseColor("#0F766E"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(4f);
        bgPaint.setColor(Color.parseColor("#E2E8F0"));
    }

    public void setImageBitmap(Bitmap bmp) {
        this.sourceBitmap = bmp;
        this.userZoom = 1f;
        this.offsetX = 0f;
        this.offsetY = 0f;
        recomputeBaseScale();
        invalidate();
    }

    public boolean hasBitmap() {
        return sourceBitmap != null;
    }

    public void setZoomFactor(float zoom) {
        this.userZoom = Math.max(1f, Math.min(3.5f, zoom));
        clampOffsets();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int size = Math.min(w, Math.round(240 * getResources().getDisplayMetrics().density));
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        recomputeBaseScale();
    }

    private void recomputeBaseScale() {
        if (sourceBitmap == null || getWidth() <= 0 || getHeight() <= 0) return;
        float sx = (float) getWidth() / sourceBitmap.getWidth();
        float sy = (float) getHeight() / sourceBitmap.getHeight();
        // Cover the square viewport completely
        baseScale = Math.max(sx, sy);
        clampOffsets();
    }

    private void clampOffsets() {
        if (sourceBitmap == null || getWidth() <= 0) return;
        float totalScale = baseScale * userZoom;
        float drawnW = sourceBitmap.getWidth() * totalScale;
        float drawnH = sourceBitmap.getHeight() * totalScale;
        float maxDx = Math.max(0f, (drawnW - getWidth()) / 2f);
        float maxDy = Math.max(0f, (drawnH - getHeight()) / 2f);
        offsetX = Math.max(-maxDx, Math.min(maxDx, offsetX));
        offsetY = Math.max(-maxDy, Math.min(maxDy, offsetY));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (sourceBitmap == null) return false;
        // Prevent parent ScrollView from intercepting drag inside crop box
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lastTouchX = event.getX();
            lastTouchY = event.getY();
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            float dx = event.getX() - lastTouchX;
            float dy = event.getY() - lastTouchY;
            offsetX += dx;
            offsetY += dy;
            clampOffsets();
            lastTouchX = event.getX();
            lastTouchY = event.getY();
            invalidate();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int size = Math.min(getWidth(), getHeight());
        canvas.drawRect(0, 0, size, size, bgPaint);

        if (sourceBitmap != null) {
            float totalScale = baseScale * userZoom;
            float drawnW = sourceBitmap.getWidth() * totalScale;
            float drawnH = sourceBitmap.getHeight() * totalScale;
            float left = (size - drawnW) / 2f + offsetX;
            float top = (size - drawnH) / 2f + offsetY;
            Matrix m = new Matrix();
            m.postScale(totalScale, totalScale);
            m.postTranslate(left, top);
            canvas.drawBitmap(sourceBitmap, m, null);
        }

        RectF frame = new RectF(2, 2, size - 2, size - 2);
        canvas.drawRect(frame, borderPaint);
    }

    public Bitmap cropToSquareBitmap(int targetSizePx) {
        if (sourceBitmap == null) return null;
        int viewSize = Math.max(1, Math.min(getWidth(), getHeight()));
        Bitmap out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.drawColor(Color.WHITE);

        float ratioToOut = (float) targetSizePx / (float) viewSize;
        float totalScale = baseScale * userZoom * ratioToOut;
        float drawnW = sourceBitmap.getWidth() * totalScale;
        float drawnH = sourceBitmap.getHeight() * totalScale;
        float left = (targetSizePx - drawnW) / 2f + (offsetX * ratioToOut);
        float top = (targetSizePx - drawnH) / 2f + (offsetY * ratioToOut);

        Matrix m = new Matrix();
        m.postScale(totalScale, totalScale);
        m.postTranslate(left, top);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(sourceBitmap, m, p);
        return out;
    }
}
