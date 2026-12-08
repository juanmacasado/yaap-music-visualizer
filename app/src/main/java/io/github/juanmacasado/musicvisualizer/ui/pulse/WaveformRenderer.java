// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;

/** A filled spectrum outline: straight segments between bar tops over a translucent area. */
final class WaveformRenderer implements PulseRenderer {
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path(), area = new Path();

    WaveformRenderer() {
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        if (l.count < 2) return false;
        outline.setStrokeWidth(2 * l.density);
        outline.setStrokeCap(l.radius > 0 ? Paint.Cap.ROUND : Paint.Cap.BUTT);
        outline.setColor(frame.color);
        fill.setColor(Colors.withAlpha(frame.color, 0x5a));
        line.reset();
        area.reset();
        area.moveTo(l.center(0), l.baseline);
        for (int i = 0; i < l.count; i++) {
            float x = l.center(i), y = l.top(frame.levels[i]);
            if (i == 0) line.moveTo(x, y);
            else line.lineTo(x, y);
            area.lineTo(x, y);
        }
        area.lineTo(l.center(l.count - 1), l.baseline);
        area.close();
        canvas.drawPath(area, fill);
        canvas.drawPath(line, outline);
        return false;
    }
}
