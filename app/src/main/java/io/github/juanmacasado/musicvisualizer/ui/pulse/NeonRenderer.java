// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;

/** Thin white tubes with a blurred halo in the Pulse color. */
final class NeonRenderer implements PulseRenderer {
    private final Paint glow = stroke(), core = stroke();
    private float blurDensity;

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        if (blurDensity != l.density) {
            blurDensity = l.density;
            glow.setMaskFilter(new BlurMaskFilter(4 * l.density, BlurMaskFilter.Blur.NORMAL));
        }
        glow.setStrokeWidth(Math.max(2 * l.density, l.barWidth * .8f));
        core.setStrokeWidth(Math.max(l.density, l.barWidth * .3f));
        glow.setColor(Colors.withAlpha(frame.color, 190));
        core.setColor(Colors.shift(frame.color, 160, 160, 160));
        for (int i = 0; i < l.count; i++) {
            float h = frame.levels[i] * l.maxHeight;
            if (h <= 0) continue;
            float x = l.center(i), cap = core.getStrokeWidth() / 2;
            float top = Math.min(l.baseline - h + cap, l.baseline - cap);
            canvas.drawLine(x, l.baseline - cap, x, top, glow);
            canvas.drawLine(x, l.baseline - cap, x, top, core);
        }
        return false;
    }

    private static Paint stroke() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        return p;
    }
}
