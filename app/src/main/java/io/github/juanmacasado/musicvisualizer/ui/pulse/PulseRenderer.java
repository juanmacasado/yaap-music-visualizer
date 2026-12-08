// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;

/**
 * Draws one Pulse style inside the band described by {@link PulseFrame#layout}. Renderers run on
 * SystemUI's main thread, so {@link #draw} must not allocate or block.
 */
public interface PulseRenderer {
    /** Draws a frame; returns true while the style keeps animating without new audio. */
    boolean draw(Canvas canvas, PulseFrame frame);

    /** Drops animation state, for example after the lock screen was hidden. */
    default void reset() {}
}
