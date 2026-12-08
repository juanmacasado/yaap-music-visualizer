// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;

/** A single smooth line through the bar tops. */
final class MinimalWaveRenderer implements PulseRenderer {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    MinimalWaveRenderer() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        if (l.count < 2) return false;
        paint.setStrokeWidth(1.5f * l.density);
        paint.setColor(Colors.withAlpha(frame.color, 200));
        Curves.smooth(path, l, frame.levels, false);
        canvas.drawPath(path, paint);
        return false;
    }
}
