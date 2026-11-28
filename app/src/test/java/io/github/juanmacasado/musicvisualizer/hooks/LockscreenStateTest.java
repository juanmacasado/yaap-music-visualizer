// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

/**
 * Window-state fixtures shaped like YAAP's NotificationShadeWindowState on each Android version.
 */
public final class LockscreenStateTest {
    @SuppressWarnings("unused") // Fields are read by reflection.
    private static class State15 {
        boolean keyguardShowing = true;
        int statusBarState = 1;
        boolean shadeOrQsExpanded = true;
        boolean keyguardOccluded,
                keyguardGoingAway,
                keyguardFadingAway,
                bouncerShowing,
                dozing,
                qsExpanded,
                keyguardNeedsInput,
                remoteInputActive,
                isSwitchingUsers,
                communalVisible,
                glanceableHubShowing,
                dreaming,
                launchingActivityFromNotification,
                lightRevealScrimOpaque;
    }

    @SuppressWarnings("unused")
    private static class State16 extends State15 {
        boolean isOnOrGoingToDream;
    }

    @SuppressWarnings("unused")
    private static final class State17 extends State16 {
        boolean isAnimatingGoneToAod, isAnimatingSurfaceBehind, launchingActivityFromWidget;
    }

    @SuppressWarnings("unused")
    private static final class WrongType extends State15 {
        int qsExpanded;
    }

    private static String block(Object state, Class<?> type, int sdk)
            throws ReflectiveOperationException {
        return VisualizerRuntime.windowStateBlock(state, ContractVerifier.windowGuards(type, sdk));
    }

    @Test
    public void expandedKeyguardIsAllowed() throws Exception {
        assertNull(block(new State17(), State17.class, 37));
    }

    @Test
    public void quickSettingsLockedShadePinAodAndUnlockAreBlocked() throws Exception {
        State17 state = new State17();
        state.qsExpanded = true;
        assertEquals("window state: qsExpanded", block(state, State17.class, 37));
        state.qsExpanded = false;
        state.statusBarState = 2;
        assertEquals("window state: statusBarState=2", block(state, State17.class, 37));
        state.statusBarState = 1;
        state.bouncerShowing = true;
        assertEquals("window state: bouncerShowing", block(state, State17.class, 37));
        state.bouncerShowing = false;
        state.dozing = true;
        assertEquals("window state: dozing", block(state, State17.class, 37));
        state.dozing = false;
        state.keyguardGoingAway = true;
        assertEquals("window state: keyguardGoingAway", block(state, State17.class, 37));
    }

    @Test
    public void olderLayoutsUseTheirOwnGuards() throws Exception {
        State15 old = new State15();
        assertNull(block(old, State15.class, 35));
        old.dozing = true;
        assertEquals("window state: dozing", block(old, State15.class, 35));
        ContractVerifier.windowGuards(State16.class, 36);
    }

    @Test
    public void unknownGuardLayoutsAreRejected() {
        assertThrows(
                ReflectiveOperationException.class,
                () -> ContractVerifier.windowGuards(State15.class, 36));
        assertThrows(
                ReflectiveOperationException.class,
                () -> ContractVerifier.windowGuards(State16.class, 37));
        assertThrows(
                ReflectiveOperationException.class,
                () -> ContractVerifier.windowGuards(WrongType.class, 35));
    }
}
