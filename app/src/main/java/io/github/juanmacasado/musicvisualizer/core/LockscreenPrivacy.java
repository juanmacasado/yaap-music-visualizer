// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/**
 * Lock screen privacy choices made by the user or a device admin.
 *
 * <p>The overlay is visible while the device is locked, so it follows the same choices as
 * SystemUI's lock screen media controls. Hiding sensitive notification content does not hide album
 * artwork, as in the lock screen media player. A device admin can still require redacted
 * notifications, which hides artwork and colors taken from it.
 */
public record LockscreenPrivacy(
        boolean showNotifications,
        boolean showMediaControls,
        boolean adminHidesNotifications,
        boolean adminRedactsNotifications) {

    /** Used when the settings cannot be read. */
    public static final LockscreenPrivacy HIDDEN = new LockscreenPrivacy(false, false, true, true);

    /** Whether any effect may reveal that media is playing. */
    public boolean mayShowMedia() {
        return showNotifications && showMediaControls && !adminHidesNotifications;
    }

    /** Whether album artwork or colors derived from it may be shown. */
    public boolean mayShowArtwork() {
        return mayShowMedia() && !adminRedactsNotifications;
    }
}
