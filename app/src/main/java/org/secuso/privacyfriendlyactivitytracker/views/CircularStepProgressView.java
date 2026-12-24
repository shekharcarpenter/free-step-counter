package org.secuso.privacyfriendlyactivitytracker.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.Nullable;

/**
 * Custom glowing circular progress ring for step tracking.
 * Smoothly animates progress arcs and notifies listeners of intermediate step counts.
 */
public class CircularStepProgressView extends View {

    public interface OnStepAnimationListener {
        void onAnimatedStepsChanged(int animatedSteps);
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private int goalSteps = 10000;
    private int targetSteps = 0;
    private float animatedSteps = 0f;
    private ValueAnimator animator;
    private OnStepAnimationListener animationListener;

    public CircularStepProgressView(Context context) {
        super(context);
        init();
    }

    public CircularStepProgressView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CircularStepProgressView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(1.5f * density);
        trackPaint.setColor(Color.argb(72, 255, 255, 255));

        glowOuterPaint.setStyle(Paint.Style.STROKE);
        glowOuterPaint.setStrokeCap(Paint.Cap.ROUND);
        glowOuterPaint.setStrokeWidth(16f * density);
        glowOuterPaint.setColor(Color.argb(38, 255, 255, 255));

        glowInnerPaint.setStyle(Paint.Style.STROKE);
        glowInnerPaint.setStrokeCap(Paint.Cap.ROUND);
        glowInnerPaint.setStrokeWidth(9f * density);
        glowInnerPaint.setColor(Color.argb(90, 255, 255, 255));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setStrokeWidth(4.5f * density);
        progressPaint.setColor(Color.WHITE);
    }

    public void setOnStepAnimationListener(@Nullable OnStepAnimationListener listener) {
        this.animationListener = listener;
    }

    public void setSteps(int steps, int goal, boolean animate) {
        this.goalSteps = Math.max(1, goal);
        this.targetSteps = Math.max(0, steps);

        if (animator != null) {
            animator.cancel();
        }

        if (!animate) {
            animatedSteps = targetSteps;
            invalidate();
            if (animationListener != null) {
                animationListener.onAnimatedStepsChanged(Math.round(animatedSteps));
            }
            return;
        }

        float start = animatedSteps;
        animator = ValueAnimator.ofFloat(start, targetSteps);
        animator.setDuration(650);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(anim -> {
            animatedSteps = (float) anim.getAnimatedValue();
            invalidate();
            if (animationListener != null) {
                animationListener.onAnimatedStepsChanged(Math.round(animatedSteps));
            }
        });
        animator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float pad = 16f * getResources().getDisplayMetrics().density;
        float size = Math.min(w, h) - pad * 2f;
        float left = (w - size) / 2f;
        float top = (h - size) / 2f;
        arcBounds.set(left, top, left + size, top + size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (arcBounds.isEmpty()) return;

        float cx = arcBounds.centerX();
        float cy = arcBounds.centerY();
        float radius = arcBounds.width() / 2f;

        // Subtle background track ring
        canvas.drawCircle(cx, cy, radius, trackPaint);

        float ratio = Math.min(1f, Math.max(0f, animatedSteps / goalSteps));
        float sweepAngle = 360f * ratio;
        if (sweepAngle > 0.2f) {
            canvas.drawArc(arcBounds, -90f, sweepAngle, false, glowOuterPaint);
            canvas.drawArc(arcBounds, -90f, sweepAngle, false, glowInnerPaint);
            canvas.drawArc(arcBounds, -90f, sweepAngle, false, progressPaint);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }
}
