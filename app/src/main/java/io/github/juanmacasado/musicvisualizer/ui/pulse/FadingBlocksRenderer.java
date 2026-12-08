// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;
import java.util.Arrays;

/**
 * Bars made of stacked blocks. Each bar leaves a ghost of its recent peak that fades and sinks, so
 * the blocks appear to dissolve after a beat.
 */
final class FadingBlocksRenderer implements PulseRenderer {
    private static final float BLOCK_DP = 4, BLOCK_GAP_DP = 1.5f;

    /** Ghost levels fall this much per second and fade out over the same distance. */
    private static final float GHOST_FALL_PER_SECOND = .55f;

    private final Paint paint = new Paint();
    private float[] ghosts = new float[0];

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        if (ghosts.length != l.count) ghosts = new float[l.count];
        float block = BLOCK_DP * l.density, step = block + BLOCK_GAP_DP * l.density;
        boolean fading = false;
        for (int i = 0; i < l.count; i++) {
            float level = frame.levels[i];
            ghosts[i] = Math.max(level, ghosts[i] - GHOST_FALL_PER_SECOND * frame.dt);
            int lit = (int) (level * l.maxHeight / step);
            int ghost = (int) (ghosts[i] * l.maxHeight / step);
            float left = l.left(i), right = l.right(i);
            for (int b = 0; b < ghost; b++) {
                float bottom = l.baseline - b * step;
                if (b < lit) {
                    paint.setColor(frame.color);
                } else {
                    // Fainter the further the block sits above the live level.
                    float fade = 1 - (b - lit + 1) / (float) Math.max(1, ghost - lit + 1);
                    paint.setColor(Colors.withAlpha(frame.color, (int) (150 * fade)));
                }
                canvas.drawRect(left, bottom - block, right, bottom, paint);
            }
            fading |= ghosts[i] > level + .002f;
        }
        return fading;
    }

    @Override
    public void reset() {
        Arrays.fill(ghosts, 0);
    }
}
