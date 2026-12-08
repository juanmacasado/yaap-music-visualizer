// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/**
 * Where the Pulse band sits and how its bars divide the width. All values are pixels; the band
 * spans {@code [baseline - maxHeight, baseline]} vertically and the full view width.
 */
public final class PulseLayout {
    public final int count;
    public final float width, baseline, maxHeight, cell, gap, barWidth, radius, density;

    private PulseLayout(
            int count,
            float width,
            float baseline,
            float maxHeight,
            float gap,
            float radius,
            float density) {
        this.count = count;
        this.width = width;
        this.baseline = baseline;
        this.maxHeight = maxHeight;
        this.cell = count > 0 ? width / count : 0;
        this.gap = gap;
        this.barWidth = Math.max(0, cell - gap);
        this.radius = radius;
        this.density = density;
    }

    public static PulseLayout of(int viewWidth, int viewHeight, float density, Options options) {
        float baseline = Math.max(0, viewHeight - options.bottomDp * density);
        float maxHeight = Math.min(options.heightDp * density, baseline);
        float cell = options.bars > 0 ? viewWidth / (float) options.bars : 0;
        float gap = cell * options.gapPercent / 100f;
        float radius = Math.min(options.radiusDp * density, Math.max(0, cell - gap) / 2);
        return new PulseLayout(options.bars, viewWidth, baseline, maxHeight, gap, radius, density);
    }

    public float left(int bar) {
        return bar * cell + gap / 2;
    }

    public float right(int bar) {
        return left(bar) + barWidth;
    }

    public float center(int bar) {
        return (bar + .5f) * cell;
    }

    /** The y coordinate of a bar's top at {@code level} from 0 to 1. */
    public float top(float level) {
        return baseline - Math.max(0, Math.min(1, level)) * maxHeight;
    }
}
