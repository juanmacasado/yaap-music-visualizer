// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import org.junit.Test;

public final class VisibilityPolicyTest {
    private static final Options ART = new Options(Map.of("art", true, "pulse", false));

    @Test
    public void preparesOnlyEnabledEffectsForThePrimaryUser() {
        assertFalse(
                "both off",
                VisibilityPolicy.mayPrepare(
                        new Options(Map.of("art", false, "pulse", false)), true, false));
        assertFalse(
                "unreadable config stays passive",
                VisibilityPolicy.mayPrepare(Options.DISABLED, true, false));
        assertFalse(
                "defaults stay passive",
                VisibilityPolicy.mayPrepare(new Options(Map.of()), true, false));
        assertTrue(VisibilityPolicy.mayPrepare(ART, true, false));
        assertTrue(
                VisibilityPolicy.mayPrepare(
                        new Options(Map.of("art", false, "pulse", true)), true, false));
        assertFalse(VisibilityPolicy.mayPrepare(ART, false, false));
        assertFalse("user switch stays blocked", VisibilityPolicy.mayPrepare(ART, true, true));
    }

    @Test
    public void sensorBoundsMustMatchTheDisplay() {
        assertTrue(
                VisibilityPolicy.validSensorBounds(
                        0, 1440, 3168, 1440, 3168, 610, 2243, 830, 2463));
        assertFalse(
                "rotated",
                VisibilityPolicy.validSensorBounds(
                        1, 1440, 3168, 1440, 3168, 610, 2243, 830, 2463));
        assertFalse(
                "resolution changed",
                VisibilityPolicy.validSensorBounds(
                        0, 1440, 3168, 1080, 2376, 610, 2243, 830, 2463));
        assertFalse(
                "empty",
                VisibilityPolicy.validSensorBounds(
                        0, 1440, 3168, 1440, 3168, 610, 2243, 610, 2463));
        assertFalse(
                "outside display",
                VisibilityPolicy.validSensorBounds(
                        0, 1440, 3168, 1440, 3168, 610, 2243, 1441, 2463));
    }
}
