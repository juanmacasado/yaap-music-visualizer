// SPDX-License-Identifier: GPL-3.0-only
package dev.yaap.musicenhancer.core;

/**
 * Lock screen privacy choices made by the user or a device admin.
 *
 * <p>The overlay is visible while the device is locked, so it never reveals more than SystemUI's
 * own lock screen media controls. Album artwork, and colors taken from it, are treated as
 * sensitive notification content.
 */
public record LockscreenPrivacy(boolean showNotifications, boolean showSensitiveContent,
        boolean showMediaControls, boolean adminHidesNotifications, boolean adminRedactsNotifications) {

    /** Used when the settings cannot be read. */
    public static final LockscreenPrivacy HIDDEN = new LockscreenPrivacy(false, false, false, true, true);

    /** Whether any effect may reveal that media is playing. */
    public boolean mayShowMedia() {
        return showNotifications && showMediaControls && !adminHidesNotifications;
    }

    /** Whether album artwork or colors derived from it may be shown. */
    public boolean mayShowArtwork() {
        return mayShowMedia() && showSensitiveContent && !adminRedactsNotifications;
    }
}
