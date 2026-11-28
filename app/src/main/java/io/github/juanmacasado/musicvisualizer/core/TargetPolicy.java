// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import java.util.Locale;

/** Selects the ROM/device family, independently of OTA dates and incremental build IDs. */
public final class TargetPolicy {
    private TargetPolicy() {}

    public static boolean isSupportedFamily(int sdk, String fingerprint) {
        if (sdk < 35 || fingerprint == null) return false;
        int colon = fingerprint.indexOf(':');
        if (colon < 0) return false;
        String[] target = fingerprint.substring(0, colon).toLowerCase(Locale.ROOT).split("/", -1);
        return target.length == 3
                && target[0].equals("oneplus")
                && target[2].equals("waffle")
                && (target[1].equals("yaap_waffle") || target[1].matches("yaap_waffle_[a-z0-9_]+"));
    }
}
