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
    public void bothEffectsDefaultOff() {
        Options defaults = new Options(Map.of());
        assertFalse(defaults.art);
        assertFalse(defaults.pulse);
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
        assertEquals(100, bounded.blur);
        assertEquals(0, bounded.dim);
        assertEquals(96, bounded.bars);
        assertEquals(4f, bounded.gain, 0f);
        assertEquals(10, bounded.fps);
        assertEquals("manual color is opaque", 0xff334455, bounded.color);
    }

    @Test
    public void invalidTypesKeepSafeDefaults() {
        Options malformed =
                new Options(Map.of("art", "true", "pulse", 1, "bars", "32", "dim", Float.NaN));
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
        assertEquals(15, keys.size());
    }
}
