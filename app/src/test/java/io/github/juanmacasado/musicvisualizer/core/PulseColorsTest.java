// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class PulseColorsTest {
    @Test
    public void hsvMatchesThePrimaryAndSecondaryColors() {
        assertEquals(0xffff0000, PulseColors.hsv(0, 1, 1));
        assertEquals(0xffffff00, PulseColors.hsv(60, 1, 1));
        assertEquals(0xff00ff00, PulseColors.hsv(120, 1, 1));
        assertEquals(0xff00ffff, PulseColors.hsv(180, 1, 1));
        assertEquals(0xff0000ff, PulseColors.hsv(240, 1, 1));
        assertEquals(0xffff00ff, PulseColors.hsv(300, 1, 1));
        assertEquals("wraps around", 0xffff0000, PulseColors.hsv(360, 1, 1));
        assertEquals("negative hue", 0xffff00ff, PulseColors.hsv(-60, 1, 1));
        assertEquals("no saturation is gray", 0xff808080, PulseColors.hsv(200, 0, .5f));
    }

    @Test
    public void lavaLampTurnsOncePerPeriod() {
        long third = PulseColors.LAVA_LAMP_PERIOD_MS / 3;
        assertEquals(0xffff0000, PulseColors.lavaLamp(0));
        assertEquals(0xff00ff00, PulseColors.lavaLamp(third));
        assertEquals(0xff0000ff, PulseColors.lavaLamp(2 * third));
        assertEquals(
                PulseColors.lavaLamp(1234),
                PulseColors.lavaLamp(1234 + PulseColors.LAVA_LAMP_PERIOD_MS));
    }

    @Test
    public void resolvePicksTheModeSource() {
        int tint = 0x00336699, accent = 0x0012ab34;
        assertEquals(0xff336699, PulseColors.resolve(PulseColorMode.CUSTOM, tint, accent, 0));
        assertEquals(0xff336699, PulseColors.resolve(PulseColorMode.ALBUM, tint, accent, 0));
        assertEquals(0xff12ab34, PulseColors.resolve(PulseColorMode.ACCENT, tint, accent, 0));
        assertEquals(0xffff0000, PulseColors.resolve(PulseColorMode.LAVA_LAMP, tint, accent, 0));
    }

    @Test
    public void unknownIdsFallBack() {
        assertEquals(PulseColorMode.ALBUM, PulseColorMode.of(-1));
        assertEquals(PulseStyleId.SOLID, PulseStyleId.of(99));
    }
}
