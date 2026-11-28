// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/**
 * What {@link LockscreenGate} needs to know about the lock screen. Each value is read only when the
 * gate reaches it, so earlier blockers avoid touching SystemUI state at all.
 *
 * <p>Reading SystemUI may fail; the exception then propagates and the module disables itself.
 */
public interface LockscreenSignals {
    /** At least one effect is on and the primary user is active. */
    boolean effectsEnabled();

    /** The lock screen privacy settings allow media. */
    boolean mediaAllowed();

    boolean screenOffBroadcast();

    /** A finger-down hook fired and no finger-up has been seen since. */
    boolean fingerDownHooked();

    /** The shade window is attached and shown. */
    boolean windowVisible();

    boolean hasWindowState();

    boolean hasScrimController();

    boolean hasUdfpsController();

    /** A user switch was seen in this process; it never clears. */
    boolean userSwitched() throws ReflectiveOperationException;

    boolean keyguardShowing() throws ReflectiveOperationException;

    int statusBarState() throws ReflectiveOperationException;

    /** The first window guard that is set, or {@code null}. */
    String activeWindowGuard() throws ReflectiveOperationException;

    boolean bouncerViewVisible();

    /** The scrim state's name, such as {@code KEYGUARD}. */
    String scrimState() throws ReflectiveOperationException;

    boolean scrimScreenOn() throws ReflectiveOperationException;

    boolean bouncerToGoneTransition() throws ReflectiveOperationException;

    boolean occludeAnimation() throws ReflectiveOperationException;

    boolean transitionToFullShade() throws ReflectiveOperationException;

    float bouncerHiddenFraction() throws ReflectiveOperationException;

    float frontScrimAlpha() throws ReflectiveOperationException;

    boolean udfpsFingerDown() throws ReflectiveOperationException;
}
