// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/**
 * Decides whether the overlay may be shown on the lock screen right now.
 *
 * <p>There is no optimistic fallback: every signal must be known and safe. Unknown values,
 * including NaN alphas, block the overlay. The reasons are logged, so they never contain media
 * data.
 */
public final class LockscreenGate {
    /** {@code StatusBarState.KEYGUARD}; the shade (0) and locked shade (2) are excluded. */
    static final int KEYGUARD = 1;

    private LockscreenGate() {}

    /** Returns why the overlay must stay hidden, or {@code null} when it may be shown. */
    public static String blockReason(LockscreenSignals s) throws ReflectiveOperationException {
        if (!s.effectsEnabled()) return "options or user disabled";
        if (!s.mediaAllowed()) return "lock screen privacy settings hide media";
        if (s.screenOffBroadcast()) return "screen off broadcast";
        if (s.fingerDownHooked()) return "finger down";
        if (!s.windowVisible()) return "window hidden or detached";
        if (!s.hasWindowState()) return "missing window state";
        if (!s.hasScrimController()) return "missing scrim controller";
        if (!s.hasUdfpsController()) return "missing UDFPS controller";
        if (s.userSwitched()) return "user switched";
        String window = windowBlock(s);
        if (window != null) return window;
        if (s.bouncerViewVisible()) return "bouncer view visible";
        String scrim = s.scrimState();
        if (!"KEYGUARD".equals(scrim)) return "scrim state=" + scrim;
        if (!s.scrimScreenOn()) return "scrim reports screen off";
        if (s.bouncerToGoneTransition()) return "bouncer transition";
        if (s.occludeAnimation()) return "occlusion transition";
        if (s.transitionToFullShade()) return "shade transition";
        float bouncerHidden = s.bouncerHiddenFraction();
        if (!(bouncerHidden >= 1f)) return "bouncer hidden fraction=" + bouncerHidden;
        float alpha = s.frontScrimAlpha();
        if (!(alpha <= .001f)) return "front scrim alpha=" + alpha;
        if (s.udfpsFingerDown()) return "UDFPS reports finger down";
        return null;
    }

    /**
     * The window-state part of the gate. YAAP's lock screen itself expands the shade window, so the
     * dedicated QS flag is among the guards and the status bar state must be KEYGUARD.
     */
    public static String windowBlock(LockscreenSignals s) throws ReflectiveOperationException {
        if (!s.keyguardShowing()) return "window state: keyguard not showing";
        int status = s.statusBarState();
        if (status != KEYGUARD) return "window state: statusBarState=" + status;
        String guard = s.activeWindowGuard();
        if (guard != null) return "window state: " + guard;
        return null;
    }
}
