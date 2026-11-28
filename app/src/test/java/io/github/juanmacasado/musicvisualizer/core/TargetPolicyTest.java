// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class TargetPolicyTest {
    @Test
    public void acceptsYaapWaffleBuilds() {
        assertTrue(
                TargetPolicy.isSupportedFamily(
                        37, "OnePlus/yaap_waffle/waffle:17/a/b:user/release-keys"));
        assertTrue(
                "OTA and flavor independent",
                TargetPolicy.isSupportedFamily(
                        38, "OnePlus/yaap_waffle_gapps/waffle:18/new/date:user/release-keys"));
    }

    @Test
    public void rejectsOtherRomsDevicesAndOlderAndroid() {
        assertFalse(
                TargetPolicy.isSupportedFamily(
                        37, "OnePlus/lineage_waffle/waffle:17/a/b:user/release-keys"));
        assertFalse(
                TargetPolicy.isSupportedFamily(
                        37, "OnePlus/yaap_waffle/other:17/a/b:user/release-keys"));
        assertFalse(
                TargetPolicy.isSupportedFamily(
                        34, "OnePlus/yaap_waffle/waffle:14/a/b:user/release-keys"));
        assertFalse(TargetPolicy.isSupportedFamily(37, null));
    }
}
