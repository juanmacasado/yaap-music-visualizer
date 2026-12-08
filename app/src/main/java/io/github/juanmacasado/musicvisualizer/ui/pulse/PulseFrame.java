// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import io.github.juanmacasado.musicvisualizer.core.PulseLayout;

/** Everything a renderer needs for one frame. One instance is reused for every frame. */
public final class PulseFrame {
    /** Smoothed bar levels from 0 to 1, one per bar. */
    public float[] levels;

    public PulseLayout layout;

    /** Opaque ARGB color for this frame. */
    public int color;

    /** Seconds since the previous frame, at most 0.1. */
    public float dt;

    public long uptimeMs;
}
