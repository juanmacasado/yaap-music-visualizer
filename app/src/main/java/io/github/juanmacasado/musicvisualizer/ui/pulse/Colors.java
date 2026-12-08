// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

/** Small ARGB helpers that avoid android.graphics.Color in hot paths. */
final class Colors {
    private Colors() {}

    static int withAlpha(int color, int alpha) {
        return Math.max(0, Math.min(255, alpha)) << 24 | (color & 0xffffff);
    }

    /** Multiplies the RGB channels by {@code factor} and sets the alpha. */
    static int shade(int color, float factor, int alpha) {
        int r = Math.min(255, (int) (((color >> 16) & 0xff) * factor));
        int g = Math.min(255, (int) (((color >> 8) & 0xff) * factor));
        int b = Math.min(255, (int) ((color & 0xff) * factor));
        return withAlpha(r << 16 | g << 8 | b, alpha);
    }

    /** Adds {@code dr}, {@code dg} and {@code db} to the channels, clamped. */
    static int shift(int color, int dr, int dg, int db) {
        int r = Math.max(0, Math.min(255, ((color >> 16) & 0xff) + dr));
        int g = Math.max(0, Math.min(255, ((color >> 8) & 0xff) + dg));
        int b = Math.max(0, Math.min(255, (color & 0xff) + db));
        return 0xff000000 | r << 16 | g << 8 | b;
    }
}
