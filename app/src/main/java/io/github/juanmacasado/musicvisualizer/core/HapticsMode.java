// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** When bass beats vibrate the phone. The ids are stored in the settings: never reorder them. */
public enum HapticsMode {
    OFF(0),
    /** Only while Pulse is on screen. */
    WITH_PULSE(1),
    /** Whenever music plays, also with the screen off or unlocked. Pulse must be enabled. */
    WHILE_PLAYING(2);

    public final int id;

    HapticsMode(int id) {
        this.id = id;
    }

    public static HapticsMode of(int id) {
        for (HapticsMode mode : values()) if (mode.id == id) return mode;
        return OFF;
    }
}
