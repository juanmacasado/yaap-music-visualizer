// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** Pulse drawing styles. The ids are stored in the settings: never reorder or reuse them. */
public enum PulseStyleId {
    SOLID(0),
    FADING_BLOCKS(1),
    NEON(2),
    METER(3),
    MINIMAL_WAVE(4),
    SPARKLES(5),
    MATRIX(6),
    PARTICLES(7),
    WAVEFORM(8);

    public final int id;

    PulseStyleId(int id) {
        this.id = id;
    }

    /** Unknown ids fall back to the solid bars. */
    public static PulseStyleId of(int id) {
        for (PulseStyleId style : values()) if (style.id == id) return style;
        return SOLID;
    }
}
