// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import io.github.juanmacasado.musicvisualizer.core.Options;
import java.util.Arrays;

public final class PulseView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Options options;
    private float[] target = new float[32], levels = new float[32];
    private long lastData, lastDraw;
    private int tint = Options.DEFAULT_COLOR;

    public PulseView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
    }

    /** The caller picks the tint, since album colors depend on lock screen privacy. */
    public void configure(Options value, int color) {
        options = value;
        tint = color;
        if (target.length != value.bars) {
            target = new float[value.bars];
            levels = new float[value.bars];
        }
        invalidate();
    }

    public void data(float[] bands) {
        if (bands.length != target.length) return;
        System.arraycopy(bands, 0, target, 0, bands.length);
        lastData = SystemClock.uptimeMillis();
        invalidate();
    }

    public void clear() {
        Arrays.fill(target, 0);
        Arrays.fill(levels, 0);
        lastData = lastDraw = 0;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (options == null || getVisibility() != VISIBLE) return;
        long now = SystemClock.uptimeMillis();
        float dt = lastDraw == 0 ? 1f / 30 : Math.min(.1f, (now - lastDraw) / 1000f);
        lastDraw = now;
        if (now - lastData > 500) Arrays.fill(target, 0);
        float density = getResources().getDisplayMetrics().density;
        float bottom = getHeight() - options.bottomDp * density;
        float height = Math.min(options.heightDp * density, Math.max(0, bottom));
        float cell = getWidth() / (float) levels.length, gap = cell * options.gapPercent / 100f;
        paint.setColor(tint);
        boolean moving = false;
        for (int i = 0; i < levels.length; i++) {
            float tau = target[i] > levels[i] ? .045f : .22f;
            levels[i] += (target[i] - levels[i]) * (1 - (float) Math.exp(-dt / tau));
            if (levels[i] < .002f && target[i] == 0) levels[i] = 0;
            float h = levels[i] * height;
            if (h > 0)
                canvas.drawRoundRect(
                        i * cell + gap / 2,
                        bottom - h,
                        (i + 1) * cell - gap / 2,
                        bottom,
                        Math.min(options.radiusDp * density, (cell - gap) / 2),
                        Math.min(options.radiusDp * density, h / 2),
                        paint);
            moving |= Math.abs(levels[i] - target[i]) > .002f || target[i] > .002f;
        }
        if (moving) postInvalidateDelayed(1000 / options.fps);
    }
}
