package org.secuso.privacyfriendlyactivitytracker.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Interactive curved blue arc slider for selecting water intake ounces (2..24 oz).
 */
public class CurvedArcSeekBar extends View {

    public interface OnValueChangeListener {
        void onValueChanged(int valueOz);
    }

    private final Paint trackGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbDotBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arcPath = new Path();
    private final RectF pillRect = new RectF();

    private int minValue = 2;
    private int maxValue = 24;
    private int value = 12;
    private float density;
    private OnValueChangeListener listener;

    public CurvedArcSeekBar(Context context) {
        super(context);
        init();
    }

    public CurvedArcSeekBar(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CurvedArcSeekBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;

        trackGlowPaint.setStyle(Paint.Style.STROKE);
        trackGlowPaint.setStrokeCap(Paint.Cap.ROUND);
        trackGlowPaint.setStrokeWidth(11f * density);
        trackGlowPaint.setColor(Color.argb(90, 30, 136, 229));

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setStrokeWidth(7f * density);
        trackPaint.setColor(Color.rgb(30, 136, 229));

        thumbPillPaint.setStyle(Paint.Style.FILL);
        thumbPillPaint.setColor(Color.argb(95, 255, 255, 255));

        thumbStrokePaint.setStyle(Paint.Style.STROKE);
        thumbStrokePaint.setStrokeWidth(1.5f * density);
        thumbStrokePaint.setColor(Color.argb(195, 255, 255, 255));

        thumbDotPaint.setStyle(Paint.Style.FILL);
        thumbDotPaint.setColor(Color.rgb(30, 136, 229));

        thumbDotBorderPaint.setStyle(Paint.Style.STROKE);
        thumbDotBorderPaint.setStrokeWidth(2f * density);
        thumbDotBorderPaint.setColor(Color.WHITE);
    }

    public void setOnValueChangeListener(@Nullable OnValueChangeListener listener) {
        this.listener = listener;
    }

    public int getValue() {
        return value;
    }

    public void setValue(int newValue) {
        int clamped = Math.max(minValue, Math.min(maxValue, newValue));
        if (clamped != value) {
            value = clamped;
            invalidate();
            if (listener != null) {
                listener.onValueChanged(value);
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float padX = 24f * density;
        float startX = padX;
        float endX = w - padX;
        float baseY = h - 14f * density;
        float ctrlX = w / 2f;
        float ctrlY = 4f * density;

        arcPath.reset();
        arcPath.moveTo(startX, baseY);
        arcPath.quadTo(ctrlX, ctrlY, endX, baseY);

        canvas.drawPath(arcPath, trackGlowPaint);
        canvas.drawPath(arcPath, trackPaint);

        // Compute point along quadratic Bezier at t
        float t = (float) (value - minValue) / (float) (maxValue - minValue);
        float oneMinusT = 1f - t;
        float thumbX = oneMinusT * oneMinusT * startX + 2f * oneMinusT * t * ctrlX + t * t * endX;
        float thumbY = oneMinusT * oneMinusT * baseY + 2f * oneMinusT * t * ctrlY + t * t * baseY;

        float pillW = 42f * density;
        float pillH = 24f * density;
        pillRect.set(thumbX - pillW / 2f, thumbY - pillH / 2f, thumbX + pillW / 2f, thumbY + pillH / 2f);
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, thumbPillPaint);
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, thumbStrokePaint);

        float dotR = 6f * density;
        canvas.drawCircle(thumbX, thumbY, dotR, thumbDotPaint);
        canvas.drawCircle(thumbX, thumbY, dotR, thumbDotBorderPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float w = getWidth();
        if (w <= 0) return super.onTouchEvent(event);

        float padX = 24f * density;
        float usableW = Math.max(1f, w - padX * 2f);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                float fraction = Math.max(0f, Math.min(1f, (event.getX() - padX) / usableW));
                int newVal = Math.round(minValue + fraction * (maxValue - minValue));
                setValue(newVal);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                return true;
        }
        return super.onTouchEvent(event);
    }
}
