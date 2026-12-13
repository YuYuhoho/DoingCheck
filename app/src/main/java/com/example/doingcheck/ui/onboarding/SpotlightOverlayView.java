package com.example.doingcheck.ui.onboarding;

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
 * Full-screen dimmed overlay that cuts out a rounded spotlight window around a target view
 * and consumes all touch events so underlying buttons cannot be triggered during onboarding.
 */
public class SpotlightOverlayView extends View {

    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path scrimPath = new Path();
    private RectF targetRect = null;
    private float cornerRadiusPx;

    public SpotlightOverlayView(Context context) {
        super(context);
        init(context);
    }

    public SpotlightOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public SpotlightOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        cornerRadiusPx = 16f * density;

        scrimPaint.setColor(Color.parseColor("#B8111827"));
        scrimPaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(Color.parseColor("#FFFFFF"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2.5f * density);
    }

    public void setTargetRect(@Nullable RectF rect) {
        this.targetRect = rect == null ? null : new RectF(rect);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        scrimPath.reset();
        scrimPath.setFillType(Path.FillType.EVEN_ODD);
        scrimPath.addRect(0f, 0f, getWidth(), getHeight(), Path.Direction.CW);
        if (targetRect != null && !targetRect.isEmpty()) {
            scrimPath.addRoundRect(targetRect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW);
        }
        canvas.drawPath(scrimPath, scrimPaint);

        if (targetRect != null && !targetRect.isEmpty()) {
            canvas.drawRoundRect(targetRect, cornerRadiusPx, cornerRadiusPx, borderPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Consume all touches so nothing underneath the spotlight can be clicked
        return true;
    }
}
