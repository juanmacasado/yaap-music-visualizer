// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** No optimistic fallback: every required signal must be known and safe. */
public final class VisibilityPolicy {
    private VisibilityPolicy() {}

    public static boolean mayPrepare(Options options, boolean primaryUser, boolean userSwitched) {
        return (options.art || options.pulse) && primaryUser && !userSwitched;
    }

    public static boolean validSensorBounds(
            int rotation,
            int displayWidth,
            int displayHeight,
            int rootWidth,
            int rootHeight,
            int left,
            int top,
            int right,
            int bottom) {
        return rotation == 0
                && displayWidth == rootWidth
                && displayHeight == rootHeight
                && left >= 0
                && top >= 0
                && right <= displayWidth
                && bottom <= displayHeight
                && left < right
                && top < bottom;
    }
}
