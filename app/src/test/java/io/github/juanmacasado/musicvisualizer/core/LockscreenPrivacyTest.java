// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class LockscreenPrivacyTest {
    @Test
    public void defaultSettingsAllowBothEffects() {
        LockscreenPrivacy open = new LockscreenPrivacy(true, true, false, false);
        assertTrue(open.mayShowMedia());
        assertTrue(open.mayShowArtwork());
    }

    @Test
    public void unreadableSettingsFailClosed() {
        assertFalse(LockscreenPrivacy.HIDDEN.mayShowMedia());
        assertFalse(LockscreenPrivacy.HIDDEN.mayShowArtwork());
    }

    @Test
    public void hiddenNotificationsOrMediaHideEverything() {
        assertFalse(new LockscreenPrivacy(false, true, false, false).mayShowMedia());
        assertFalse(new LockscreenPrivacy(true, false, false, false).mayShowMedia());
        assertFalse(new LockscreenPrivacy(true, true, true, false).mayShowMedia());
    }

    @Test
    public void adminRedactionKeepsPulseButHidesArtwork() {
        LockscreenPrivacy redacted = new LockscreenPrivacy(true, true, false, true);
        assertTrue(redacted.mayShowMedia());
        assertFalse(redacted.mayShowArtwork());
    }
}
