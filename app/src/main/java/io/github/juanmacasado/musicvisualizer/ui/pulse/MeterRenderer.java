// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;

/**
 * A segmented level meter: green, then amber, then red segments, like an analog hi-fi display. The
 * meter keeps its classic colors whatever the color setting.
 */
final class MeterRenderer implements PulseRenderer {
    private static final int SEGMENTS = 12;
    private static final int GREEN = 0xff32dc50, AMBER = 0xffffc832, RED = 0xffff3232;
    private static final int UNLIT = 0x28646464;

    private final Paint paint = new Paint();

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        float gap = Math.max(1, l.density);
        float segment = Math.max(gap, (l.maxHeight - (SEGMENTS - 1) * gap) / SEGMENTS);
        int unlitUpTo = SEGMENTS / 2;
        for (int i = 0; i < l.count; i++) {
            int lit = (int) Math.ceil(frame.levels[i] * SEGMENTS - .05f);
            float left = l.left(i), right = l.right(i);
            for (int s = 0; s < Math.max(lit, unlitUpTo); s++) {
                float bottom = l.baseline - s * (segment + gap);
                paint.setColor(s < lit ? colorOf(s) : UNLIT);
                canvas.drawRect(left, bottom - segment, right, bottom, paint);
            }
        }
        return false;
    }

    static int colorOf(int segment) {
        if (segment < SEGMENTS * .6f) return GREEN;
        if (segment < SEGMENTS * .85f) return AMBER;
        return RED;
    }
}
