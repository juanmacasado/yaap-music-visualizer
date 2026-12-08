// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** Where the Pulse color comes from. The ids are stored in the settings: never reorder them. */
public enum PulseColorMode {
    /** The color the user typed. */
    CUSTOM(0),
    /** A color taken from the album artwork, when lock screen privacy allows it. */
    ALBUM(1),
    /** The system's Material You accent color. */
    ACCENT(2),
    /** A hue that keeps cycling through the color wheel. */
    LAVA_LAMP(3);

    public final int id;

    PulseColorMode(int id) {
        this.id = id;
    }

    /** Unknown ids fall back to the album color, the default. */
    public static PulseColorMode of(int id) {
        for (PulseColorMode mode : values()) if (mode.id == id) return mode;
        return ALBUM;
    }
}
