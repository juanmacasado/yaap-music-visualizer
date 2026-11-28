// SPDX-License-Identifier: GPL-3.0-only
package com.android.systemui.shade;

import android.content.Context;
import android.widget.FrameLayout;

/** Test fixture shaped like YAAP's Android 17 SystemUI class. Never instantiated. */
public class NotificationShadeWindowView extends FrameLayout {
    public NotificationShadeWindowView(Context context) {
        super(context);
    }

    @Override
    protected void onAttachedToWindow() {}
}
