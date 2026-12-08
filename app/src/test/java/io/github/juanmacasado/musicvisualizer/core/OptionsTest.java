// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

public final class OptionsTest {
    @Test
    public void defaultsAreTheRecommendedSetupWithBothEffectsOff() {
        Options defaults = new Options(Map.of());
        assertFalse("off until the user enables it", defaults.art);
        assertFalse("off until the user enables it", defaults.pulse);
        assertEquals(100, defaults.blur);
        assertEquals(45, defaults.dim);
        assertEquals(PulseStyleId.SOLID, defaults.style);
        assertEquals(PulseColorMode.ALBUM, defaults.colorMode);
        assertEquals(HapticsMode.OFF, defaults.haptics);
        assertFalse(defaults.preferPlayerSession);
        assertEquals(32, defaults.bars);
        assertEquals(280, defaults.heightDp);
        assertEquals(0, defaults.bottomDp);
        assertEquals(30, defaults.gapPercent);
        assertEquals(3, defaults.radiusDp);
        assertEquals(15, defaults.fps);
        assertEquals(1f, defaults.gain, 0f);
        assertEquals(0xff80cbc4, defaults.color);
        assertFalse(defaults.powerampOnly);
    }

    @Test
    public void disabledTurnsBothEffectsOff() {
        assertFalse(Options.DISABLED.art);
        assertFalse(Options.DISABLED.pulse);
    }

    @Test
    public void valuesAreClampedToTheirRanges() {
        Options bounded =
                new Options(
                        Map.of(
                                "art",
                                true,
                                "blur",
                                999,
                                "dim",
                                -1,
                                "bars",
                                999,
                                "gainPercent",
                                Integer.MAX_VALUE,
                                "fps",
                                0,
                                "color",
                                0x00334455));
        assertTrue(bounded.art);
        assertEquals("blur goes up to 200", 200, bounded.blur);
        assertEquals(0, bounded.dim);
        assertEquals(96, bounded.bars);
        assertEquals(4f, bounded.gain, 0f);
        assertEquals(10, bounded.fps);
        assertEquals("manual color is opaque", 0xff334455, bounded.color);
    }

    @Test
    public void invalidTypesKeepSafeDefaults() {
        Options malformed =
                new Options(Map.of("art", "yes", "pulse", 1, "bars", "32", "dim", Float.NaN));
        assertFalse(malformed.art);
        assertFalse(malformed.pulse);
        assertEquals(32, malformed.bars);
        assertEquals(45, malformed.dim);
    }

    @Test
    public void everySettingHasAUniqueKeyAndADefaultInRange() throws IllegalAccessException {
        Set<String> keys = new HashSet<>();
        for (Field field : Options.class.getFields()) {
            if (!Modifier.isStatic(field.getModifiers())) continue;
            Object value = field.get(null);
            if (value instanceof Options.Range range) {
                assertTrue(range.key(), range.min() <= range.defaultValue());
                assertTrue(range.key(), range.defaultValue() <= range.max());
                assertTrue("duplicate key " + range.key(), keys.add(range.key()));
            } else if (value instanceof Options.Flag flag) {
                assertTrue("duplicate key " + flag.key(), keys.add(flag.key()));
            }
        }
        assertEquals(18, keys.size());
    }

    @Test
    public void colorModeMigratesFromTheOldAlbumSwitch() {
        assertEquals(PulseColorMode.ALBUM, new Options(Map.of()).colorMode);
        assertEquals(PulseColorMode.ALBUM, new Options(Map.of("albumColors", true)).colorMode);
        assertEquals(PulseColorMode.CUSTOM, new Options(Map.of("albumColors", false)).colorMode);
        assertEquals(
                "an explicit mode wins",
                PulseColorMode.LAVA_LAMP,
                new Options(Map.of("albumColors", false, "colorMode", 3)).colorMode);
        assertEquals(
                "out of range is clamped",
                PulseColorMode.LAVA_LAMP,
                new Options(Map.of("colorMode", 99)).colorMode);
    }

    @Test
    public void styleDefaultsToSolidAndIsClamped() {
        assertEquals(PulseStyleId.SOLID, new Options(Map.of()).style);
        assertEquals(PulseStyleId.MATRIX, new Options(Map.of("style", 6)).style);
        assertEquals(PulseStyleId.WAVEFORM, new Options(Map.of("style", 42)).style);
        assertEquals(PulseStyleId.SOLID, new Options(Map.of("style", "matrix")).style);
    }

    @Test
    public void hapticsDefaultOff() {
        assertEquals(HapticsMode.OFF, new Options(Map.of()).haptics);
        assertEquals(HapticsMode.WHILE_PLAYING, new Options(Map.of("bassHaptics", 2)).haptics);
        assertEquals(HapticsMode.WHILE_PLAYING, new Options(Map.of("bassHaptics", 9)).haptics);
    }
}
