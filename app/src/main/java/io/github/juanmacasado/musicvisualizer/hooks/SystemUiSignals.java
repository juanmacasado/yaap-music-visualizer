// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import static io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.*;

import android.view.View;
import io.github.juanmacasado.musicvisualizer.core.LockscreenGate;
import io.github.juanmacasado.musicvisualizer.core.LockscreenSignals;

/**
 * Reads the {@link LockscreenGate} inputs from SystemUI objects. Every field was checked by {@link
 * ContractVerifier}; each is read only when the gate asks for it. Main thread only.
 */
final class SystemUiSignals implements LockscreenSignals {
    /** Values the runtime tracks itself, outside SystemUI's objects. */
    record Tracked(
            boolean effectsEnabled,
            boolean mediaAllowed,
            boolean screenOffBroadcast,
            boolean fingerDownHooked,
            boolean userSwitchSeen) {}

    private final Tracked tracked;
    private final View root;
    private final View bouncer;
    private final Object windowState;
    private final String[] windowGuards;
    private final Object scrim;
    private final Object udfps;
    private final Runnable onUserSwitch;

    /**
     * @param onUserSwitch called when SystemUI reports a user switch, so the runtime can remember
     *     it for the rest of the process
     */
    SystemUiSignals(
            Tracked tracked,
            View root,
            View bouncer,
            Object windowState,
            String[] windowGuards,
            Object scrim,
            Object udfps,
            Runnable onUserSwitch) {
        this.tracked = tracked;
        this.root = root;
        this.bouncer = bouncer;
        this.windowState = windowState;
        this.windowGuards = windowGuards;
        this.scrim = scrim;
        this.udfps = udfps;
        this.onUserSwitch = onUserSwitch;
    }

    /** The window-state part of the gate alone, for a given state object. */
    static String windowStateBlock(Object state, String[] guards)
            throws ReflectiveOperationException {
        Tracked none = new Tracked(false, false, false, false, false);
        return LockscreenGate.windowBlock(
                new SystemUiSignals(none, null, null, state, guards, null, null, () -> {}));
    }

    @Override
    public boolean effectsEnabled() {
        return tracked.effectsEnabled();
    }

    @Override
    public boolean mediaAllowed() {
        return tracked.mediaAllowed();
    }

    @Override
    public boolean screenOffBroadcast() {
        return tracked.screenOffBroadcast();
    }

    @Override
    public boolean fingerDownHooked() {
        return tracked.fingerDownHooked();
    }

    @Override
    public boolean windowVisible() {
        return root.isAttachedToWindow() && root.isShown();
    }

    @Override
    public boolean hasWindowState() {
        return windowState != null;
    }

    @Override
    public boolean hasScrimController() {
        return scrim != null;
    }

    @Override
    public boolean hasUdfpsController() {
        return udfps != null;
    }

    @Override
    public boolean userSwitched() throws ReflectiveOperationException {
        if (Reflect.bool(windowState, SWITCHING_USERS)) {
            onUserSwitch.run();
            return true;
        }
        return tracked.userSwitchSeen();
    }

    @Override
    public boolean keyguardShowing() throws ReflectiveOperationException {
        return Reflect.bool(windowState, KEYGUARD_SHOWING);
    }

    @Override
    public int statusBarState() throws ReflectiveOperationException {
        return Reflect.integer(windowState, STATUS_BAR_STATE);
    }

    @Override
    public String activeWindowGuard() throws ReflectiveOperationException {
        for (String name : windowGuards) if (Reflect.bool(windowState, name)) return name;
        return null;
    }

    @Override
    public boolean bouncerViewVisible() {
        return bouncer != null && bouncer.getVisibility() == View.VISIBLE;
    }

    @Override
    public String scrimState() throws ReflectiveOperationException {
        return String.valueOf(Reflect.get(scrim, SCRIM_STATE_FIELD));
    }

    @Override
    public boolean scrimScreenOn() throws ReflectiveOperationException {
        return Reflect.bool(scrim, SCRIM_SCREEN_ON);
    }

    @Override
    public boolean bouncerToGoneTransition() throws ReflectiveOperationException {
        return Reflect.bool(scrim, SCRIM_BOUNCER_TO_GONE);
    }

    @Override
    public boolean occludeAnimation() throws ReflectiveOperationException {
        return Reflect.bool(scrim, SCRIM_OCCLUDE_ANIMATION);
    }

    @Override
    public boolean transitionToFullShade() throws ReflectiveOperationException {
        return Reflect.bool(scrim, SCRIM_TO_FULL_SHADE);
    }

    @Override
    public float bouncerHiddenFraction() throws ReflectiveOperationException {
        return Reflect.decimal(scrim, SCRIM_BOUNCER_HIDDEN);
    }

    @Override
    public float frontScrimAlpha() throws ReflectiveOperationException {
        return Reflect.decimal(scrim, SCRIM_FRONT_ALPHA);
    }

    @Override
    public boolean udfpsFingerDown() throws ReflectiveOperationException {
        return Reflect.bool(udfps, FINGER_DOWN_FIELD);
    }
}
