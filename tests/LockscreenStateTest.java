// SPDX-License-Identifier: GPL-3.0-only
package dev.yaap.musicenhancer.hooks;

public final class LockscreenStateTest {
    private static class State15 {
        boolean keyguardShowing = true;
        int statusBarState = 1;
        boolean shadeOrQsExpanded = true;
        boolean keyguardOccluded, keyguardGoingAway, keyguardFadingAway, bouncerShowing, dozing,
                qsExpanded, keyguardNeedsInput, remoteInputActive, isSwitchingUsers, communalVisible,
                glanceableHubShowing, dreaming, launchingActivityFromNotification,
                lightRevealScrimOpaque;
    }
    private static class State16 extends State15 {
        boolean isOnOrGoingToDream;
    }
    private static final class State extends State16 {
        boolean isAnimatingGoneToAod, isAnimatingSurfaceBehind, launchingActivityFromWidget;
    }
    private static final class WrongType extends State15 {
        int qsExpanded;
    }

    public static void main(String[] args) throws Exception {
        State state = new State();
        require(null, state, "Normal expanded YAAP keyguard");
        state.qsExpanded = true;
        require("window state: qsExpanded", state, "Quick settings");
        state.qsExpanded = false;
        state.statusBarState = 2;
        require("window state: statusBarState=2", state, "Locked shade");
        state.statusBarState = 1;
        state.bouncerShowing = true;
        require("window state: bouncerShowing", state, "PIN UI");
        state.bouncerShowing = false;
        state.dozing = true;
        require("window state: dozing", state, "AOD");
        state.dozing = false;
        state.keyguardGoingAway = true;
        require("window state: keyguardGoingAway", state, "Unlock transition");
        checkLegacyProfiles();
        System.out.println("PASS: normal expanded keyguard allowed while QS, locked shade, PIN, AOD and unlocking remain blocked");
    }

    private static void require(String expected, State state, String context) throws Exception {
        String actual = EnhancerRuntime.windowStateBlock(state, HookContract.windowGuards(State.class, 37));
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError(context + ": " + actual);
    }

    private static void checkLegacyProfiles() throws Exception {
        State15 old = new State15();
        String[] oldGuards = HookContract.windowGuards(State15.class, 35);
        if (EnhancerRuntime.windowStateBlock(old, oldGuards) != null) throw new AssertionError("Android 15 baseline");
        old.dozing = true;
        if (!"window state: dozing".equals(EnhancerRuntime.windowStateBlock(old, oldGuards))) {
            throw new AssertionError("Android 15 AOD must be blocked");
        }
        HookContract.windowGuards(State16.class, 36);
        mustReject(State15.class, 36);
        mustReject(State16.class, 37);
        mustReject(WrongType.class, 35);
    }

    private static void mustReject(Class<?> type, int sdk) throws Exception {
        try { HookContract.windowGuards(type, sdk); }
        catch (ReflectiveOperationException expected) { return; }
        throw new AssertionError("Unknown guard layout was accepted");
    }
}
