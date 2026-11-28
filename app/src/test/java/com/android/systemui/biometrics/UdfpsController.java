// SPDX-License-Identifier: GPL-3.0-only
package com.android.systemui.biometrics;

import android.view.View;
import com.android.systemui.biometrics.shared.model.UdfpsOverlayParams;

/** Test fixture shaped like YAAP's Android 17 SystemUI class. */
@SuppressWarnings("unused")
public class UdfpsController {
    private boolean mOnFingerDown;
    private UdfpsOverlayParams mOverlayParams;

    private void onFingerDown(
            long requestId,
            int pointerId,
            float x,
            float y,
            float minor,
            float major,
            float orientation,
            long time,
            long gestureStart,
            boolean ignoreActionMove) {}

    private void onFingerUp(
            long requestId,
            View view,
            int pointerId,
            float x,
            float y,
            float minor,
            float major,
            float orientation,
            long time,
            long gestureStart,
            boolean ignoreActionMove) {}
}
