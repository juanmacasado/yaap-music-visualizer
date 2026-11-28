// SPDX-License-Identifier: GPL-3.0-only
package com.android.systemui.shade;

/** Test fixture shaped like YAAP's Android 17 SystemUI class. */
@SuppressWarnings("unused")
public class NotificationShadeWindowState {
    boolean keyguardShowing;
    int statusBarState;
    boolean keyguardOccluded, keyguardGoingAway, keyguardFadingAway, bouncerShowing, dozing;
    boolean qsExpanded, keyguardNeedsInput, remoteInputActive, isSwitchingUsers, communalVisible;
    boolean glanceableHubShowing, isOnOrGoingToDream, dreaming, isAnimatingGoneToAod;
    boolean isAnimatingSurfaceBehind, launchingActivityFromNotification;
    boolean launchingActivityFromWidget, lightRevealScrimOpaque;
}
