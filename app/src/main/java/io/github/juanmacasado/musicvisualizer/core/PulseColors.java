// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** Resolves the Pulse color for a frame. Plain Java, so the color math is unit tested. */
public final class PulseColors {
    /** One full turn of the lava lamp hue, in milliseconds. */
    public static final long LAVA_LAMP_PERIOD_MS = 18_000;

    private PulseColors() {}

    /**
     * @param tint the album or custom color the runtime chose for {@link PulseColorMode#ALBUM} and
     *     {@link PulseColorMode#CUSTOM}
     * @param accent the system accent color
     */
    public static int resolve(PulseColorMode mode, int tint, int accent, long uptimeMs) {
        return switch (mode) {
            case ACCENT -> accent | 0xff000000;
            case LAVA_LAMP -> lavaLamp(uptimeMs);
            default -> tint | 0xff000000;
        };
    }

    /** A fully saturated, opaque color whose hue turns once every {@link #LAVA_LAMP_PERIOD_MS}. */
    public static int lavaLamp(long uptimeMs) {
        long phase = Math.floorMod(uptimeMs, LAVA_LAMP_PERIOD_MS);
        return hsv(360f * phase / LAVA_LAMP_PERIOD_MS, 1f, 1f);
    }

    /** HSV to opaque ARGB; hue in degrees, saturation and value from 0 to 1. */
    public static int hsv(float hue, float saturation, float value) {
        float h = ((hue % 360f) + 360f) % 360f / 60f;
        float c = value * saturation;
        float x = c * (1 - Math.abs(h % 2 - 1));
        float r = 0, g = 0, b = 0;
        switch ((int) h) {
            case 0 -> {
                r = c;
                g = x;
            }
            case 1 -> {
                r = x;
                g = c;
            }
            case 2 -> {
                g = c;
                b = x;
            }
            case 3 -> {
                g = x;
                b = c;
            }
            case 4 -> {
                r = x;
                b = c;
            }
            default -> {
                r = c;
                b = x;
            }
        }
        float m = value - c;
        return 0xff000000 | channel(r + m) << 16 | channel(g + m) << 8 | channel(b + m);
    }

    private static int channel(float unit) {
        return Math.max(0, Math.min(255, Math.round(unit * 255)));
    }
}
