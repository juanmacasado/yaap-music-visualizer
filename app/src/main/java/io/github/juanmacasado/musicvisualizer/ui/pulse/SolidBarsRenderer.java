// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;

/** Filled bars with the corner radius from the settings. */
final class SolidBarsRenderer implements PulseRenderer {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        paint.setColor(frame.color);
        for (int i = 0; i < l.count; i++) {
            float h = frame.levels[i] * l.maxHeight;
            if (h <= 0) continue;
            float r = Math.min(l.radius, h / 2);
            canvas.drawRoundRect(
                    l.left(i), l.baseline - h, l.right(i), l.baseline, l.radius, r, paint);
        }
        return false;
    }
}
