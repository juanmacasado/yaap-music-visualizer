// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;
import java.util.Random;

/** Columns of digits, as in a terminal rain, as tall as each bar and brightest at the bottom. */
final class MatrixRenderer implements PulseRenderer {
    private static final long CHANGE_EVERY_MS = 100;

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint();
    private final Random random = new Random();
    private char[][] columns = new char[0][];
    private float charSize;
    private long lastChange;

    MatrixRenderer() {
        text.setTypeface(Typeface.MONOSPACE);
        text.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        float size = Math.max(7 * l.density, Math.min(14 * l.density, l.barWidth * .9f));
        float spacing = size * 1.15f;
        int rows = Math.max(1, (int) (l.maxHeight / spacing));
        if (columns.length != l.count || columns[0].length != rows || charSize != size) {
            charSize = size;
            text.setTextSize(size);
            columns = new char[l.count][rows];
            for (char[] column : columns) for (int r = 0; r < rows; r++) column[r] = digit();
        }
        if (frame.uptimeMs - lastChange >= CHANGE_EVERY_MS) {
            lastChange = frame.uptimeMs;
            for (char[] column : columns) {
                if (random.nextFloat() >= .4f) continue;
                for (int k = 1 + random.nextInt(3); k > 0; k--)
                    column[random.nextInt(rows)] = digit();
            }
        }
        int bright = frame.color, medium = Colors.shade(frame.color, .86f, 200);
        int dark = Colors.shade(frame.color, .63f, 120);
        for (int i = 0; i < l.count; i++) {
            float level = frame.levels[i];
            float h = level * l.maxHeight;
            int n = Math.min(rows, (int) (h / spacing));
            if (n <= 0) continue;
            float x = l.center(i);
            glow.setColor(Colors.shade(frame.color, .78f, (int) (110 * level)));
            canvas.drawRect(
                    x - l.barWidth * .45f, l.baseline - h, x + l.barWidth * .45f, l.baseline, glow);
            for (int r = 0; r < n; r++) {
                float fade = r / (float) n;
                text.setColor(fade < .25f ? bright : fade < .6f ? medium : dark);
                canvas.drawText(columns[i], r, 1, x, l.baseline - r * spacing - size * .2f, text);
            }
        }
        return false;
    }

    private char digit() {
        return (char) ('0' + random.nextInt(10));
    }
}
