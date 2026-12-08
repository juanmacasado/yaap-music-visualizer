// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;

import java.util.Map;
import org.junit.Test;

public final class PulseLayoutTest {
    private static final float D = 3.5f; // OnePlus 12 density

    private static PulseLayout layout(int width, int height, Map<String, ?> values) {
        return PulseLayout.of(width, height, D, new Options(values));
    }

    @Test
    public void bandSitsAboveTheBottomOffset() {
        PulseLayout l = layout(1440, 3168, Map.of("heightDp", 120, "bottomDp", 48)); // 32 bars
        assertEquals(3168 - 48 * D, l.baseline, 1e-3);
        assertEquals(120 * D, l.maxHeight, 1e-3);
        assertEquals(32, l.count);
        assertEquals(45f, l.cell, 1e-3);
        assertEquals(45f * .3f, l.gap, 1e-3);
        assertEquals(45f * .7f, l.barWidth, 1e-3);
        assertEquals(3 * D, l.radius, 1e-3);
    }

    @Test
    public void barsTileTheWidth() {
        PulseLayout l = layout(1440, 3168, Map.of("bars", 64, "gapPercent", 0));
        assertEquals(0f, l.left(0), 1e-3);
        assertEquals(1440f, l.right(63), 1e-3);
        assertEquals(l.right(10), l.left(11), 1e-3);
        assertEquals(1440f / 128, l.center(0), 1e-3);
    }

    @Test
    public void topClampsTheLevel() {
        PulseLayout l = layout(1440, 3168, Map.of("heightDp", 120, "bottomDp", 48));
        assertEquals(l.baseline, l.top(-1), 1e-3);
        assertEquals(l.baseline - l.maxHeight / 2, l.top(.5f), 1e-3);
        assertEquals(l.baseline - l.maxHeight, l.top(7), 1e-3);
    }

    @Test
    public void shortViewsShrinkTheBand() {
        PulseLayout l = layout(1440, 200, Map.of("heightDp", 320, "bottomDp", 40));
        assertEquals(200 - 40 * D, l.baseline, 1e-3);
        assertEquals("never above the view", l.baseline, l.maxHeight, 1e-3);
        PulseLayout thin = layout(1440, 3168, Map.of("bars", 96, "radiusDp", 24));
        assertEquals("radius at most half a bar", thin.barWidth / 2, thin.radius, 1e-3);
    }
}
