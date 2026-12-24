package org.secuso.privacyfriendlyactivitytracker.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

/**
 * Custom vertical water tank scale view with ruler ticks, smooth rising water gradient,
 * gentle animated wave crest, and floating bubbles.
 */
public class WaterTankView extends View {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint waterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint waveHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMajorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMinorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dropletPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path clipPath = new Path();
    private final Path wavePath = new Path();
    private final RectF bounds = new RectF();

    private float cornerRadius;
    private float density;
    private float fillFraction = 0f;
    private float wavePhase = 0f;

    private ValueAnimator fillAnimator;
    private ValueAnimator waveAnimator;

    public WaterTankView(Context context) {
        super(context);
        init();
    }

    public WaterTankView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public WaterTankView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        cornerRadius = 18f * density;

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.2f * density);
        borderPaint.setColor(Color.argb(110, 255, 255, 255));

        waveHighlightPaint.setStyle(Paint.Style.FILL);
        waveHighlightPaint.setColor(Color.argb(95, 186, 230, 253));

        tickMajorPaint.setColor(Color.argb(205, 43, 140, 238));
        tickMajorPaint.setStrokeWidth(2f * density);
        tickMajorPaint.setStrokeCap(Paint.Cap.ROUND);

        tickMinorPaint.setColor(Color.argb(110, 43, 140, 238));
        tickMinorPaint.setStrokeWidth(1.6f * density);
        tickMinorPaint.setStrokeCap(Paint.Cap.ROUND);

        bubblePaint.setStyle(Paint.Style.FILL);
        bubblePaint.setColor(Color.argb(82, 255, 255, 255));

        dropletPaint.setStyle(Paint.Style.FILL);
        dropletPaint.setColor(Color.rgb(30, 136, 229));

        startWaveLoop();
    }

    private void startWaveLoop() {
        waveAnimator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
        waveAnimator.setDuration(2600);
        waveAnimator.setRepeatCount(ValueAnimator.INFINITE);
        waveAnimator.setInterpolator(new LinearInterpolator());
        waveAnimator.addUpdateListener(a -> {
            wavePhase = (float) a.getAnimatedValue();
            if (fillFraction > 0.01f) {
                invalidate();
            }
        });
        waveAnimator.start();
    }

    public void setProgress(int consumed, int goal, boolean animate) {
        float target = goal <= 0 ? 0f : Math.min(1f, Math.max(0f, (float) consumed / (float) goal));
        if (fillAnimator != null) {
            fillAnimator.cancel();
        }
        if (!animate) {
            fillFraction = target;
            invalidate();
            return;
        }
        fillAnimator = ValueAnimator.ofFloat(fillFraction, target);
        fillAnimator.setDuration(650);
        fillAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        fillAnimator.addUpdateListener(a -> {
            fillFraction = (float) a.getAnimatedValue();
            invalidate();
        });
        fillAnimator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        bounds.set(0, 0, w, h);
        clipPath.reset();
        clipPath.addRoundRect(bounds, cornerRadius, cornerRadius, Path.Direction.CW);

        bgPaint.setShader(new LinearGradient(
                0, 0, 0, h,
                new int[]{Color.rgb(255, 253, 249), Color.rgb(247, 250, 255), Color.rgb(228, 240, 253)},
                new float[]{0f, 0.65f, 1f},
                Shader.TileMode.CLAMP
        ));

        waterPaint.setShader(new LinearGradient(
                0, 0, 0, h,
                new int[]{Color.rgb(116, 192, 252), Color.rgb(44, 141, 246), Color.rgb(22, 119, 232)},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        int saveCount = canvas.save();
        canvas.clipPath(clipPath);

        // Tank background
        canvas.drawRect(0, 0, w, h, bgPaint);

        // Animated water level with gentle sine wave
        if (fillFraction > 0.005f) {
            float waterTop = h * (1f - fillFraction);
            float amplitude = Math.min(5f * density, waterTop * 0.25f);

            wavePath.reset();
            wavePath.moveTo(0, h);
            wavePath.lineTo(0, waterTop);
            int steps = 24;
            for (int i = 0; i <= steps; i++) {
                float x = (w * i) / steps;
                float y = waterTop + (float) Math.sin((i / (float) steps) * Math.PI * 2.0 + wavePhase) * amplitude;
                wavePath.lineTo(x, y);
            }
            wavePath.lineTo(w, h);
            wavePath.close();

            canvas.drawPath(wavePath, waterPaint);

            // Subtle wave crest highlight
            if (fillFraction < 0.98f) {
                canvas.drawRect(0, waterTop, w, waterTop + 2f * density, waveHighlightPaint);
            }

            // Bubbles
            float bY1 = waterTop + (h - waterTop) * 0.45f - (float) Math.sin(wavePhase) * 4f * density;
            float bY2 = waterTop + (h - waterTop) * 0.72f + (float) Math.cos(wavePhase) * 4f * density;
            float bY3 = waterTop + (h - waterTop) * 0.30f + (float) Math.sin(wavePhase * 1.3f) * 3f * density;
            if (h - waterTop > 26f * density) {
                canvas.drawCircle(w * 0.36f, bY1, 4.5f * density, bubblePaint);
                canvas.drawCircle(w * 0.72f, bY2, 6f * density, bubblePaint);
                canvas.drawCircle(w * 0.56f, bY3, 3.5f * density, bubblePaint);
            }
        }

        // Ruler ticks along the left edge (21 ticks)
        float topPad = 16f * density;
        float bottomPad = 16f * density;
        float usableH = h - topPad - bottomPad;
        float tickStartX = 10f * density;
        for (int i = 0; i <= 20; i++) {
            float y = topPad + (usableH * i) / 20f;
            boolean major = (i % 4 == 0);
            float len = major ? 20f * density : 10f * density;
            canvas.drawLine(tickStartX, y, tickStartX + len, y, major ? tickMajorPaint : tickMinorPaint);
        }

        // Small droplet icon at top-right
        drawDroplet(canvas, w - 20f * density, 20f * density, 8f * density);

        canvas.restoreToCount(saveCount);

        // Rounded border
        canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, borderPaint);
    }

    private void drawDroplet(Canvas canvas, float cx, float cy, float size) {
        Path drop = new Path();
        drop.moveTo(cx, cy - size);
        drop.cubicTo(cx + size * 0.9f, cy, cx + size * 0.85f, cy + size * 0.9f, cx, cy + size * 0.9f);
        drop.cubicTo(cx - size * 0.85f, cy + size * 0.9f, cx - size * 0.9f, cy, cx, cy - size);
        drop.close();
        canvas.drawPath(drop, dropletPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (fillAnimator != null) fillAnimator.cancel();
        if (waveAnimator != null) waveAnimator.cancel();
        super.onDetachedFromWindow();
    }
}
