// SPDX-License-Identifier: GPL-3.0-only
package dev.yaap.musicenhancer.core;

import java.util.Map;

/** Immutable, bounded snapshot; invalid values retain conservative defaults. */
public final class Options {
    public final boolean art, pulse, albumColors, powerampOnly, preferPlayerSession;
    public final int blur, dim, bars, heightDp, bottomDp, gapPercent, radiusDp, fps, color;
    public final float gain;

    public Options(Map<String, ?> values) {
        art = bool(values, "art", false);
        pulse = bool(values, "pulse", false);
        albumColors = bool(values, "albumColors", true);
        powerampOnly = bool(values, "powerampOnly", false);
        preferPlayerSession = bool(values, "preferPlayerSession", false);
        blur = number(values, "blur", 25, 0, 100);
        dim = number(values, "dim", 45, 0, 100);
        bars = number(values, "bars", 32, 8, 96);
        heightDp = number(values, "heightDp", 120, 24, 320);
        bottomDp = number(values, "bottomDp", 48, 0, 320);
        gapPercent = number(values, "gapPercent", 30, 0, 85);
        radiusDp = number(values, "radiusDp", 3, 0, 24);
        fps = number(values, "fps", 30, 10, 30);
        color =
                number(values, "color", 0xff80cbc4, Integer.MIN_VALUE, Integer.MAX_VALUE)
                        | 0xff000000;
        gain = number(values, "gainPercent", 100, 25, 400) / 100f;
    }

    private static boolean bool(Map<String, ?> m, String k, boolean d) {
        Object v = m.get(k);
        return v instanceof Boolean ? (Boolean) v : d;
    }

    private static int number(Map<String, ?> m, String k, int d, int lo, int hi) {
        Object v = m.get(k);
        return v instanceof Integer ? Math.max(lo, Math.min(hi, (Integer) v)) : d;
    }
}
