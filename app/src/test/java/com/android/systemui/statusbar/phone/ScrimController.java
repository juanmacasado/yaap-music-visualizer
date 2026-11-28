// SPDX-License-Identifier: GPL-3.0-only
package com.android.systemui.statusbar.phone;

/** Test fixture shaped like YAAP's Android 17 SystemUI class. */
@SuppressWarnings("unused")
public class ScrimController {
    private ScrimState mState;
    private boolean mScreenOn, mIsBouncerToGoneTransitionRunning, mOccludeAnimationPlaying;
    private boolean mTransitioningToFullShade;
    private float mBouncerHiddenFraction, mInFrontAlpha;

    void updateScrims() {}

    void applyAndDispatchState() {}
}
