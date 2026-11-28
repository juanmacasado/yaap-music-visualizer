// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

/** A transparent hole excludes the sensor plus margin from both art and FFT. */
public final class SafeOverlay extends FrameLayout {
    private final Path hole = new Path();
    public final ArtworkView art;
    public final PulseView pulse;

    public SafeOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        art = new ArtworkView(context);
        pulse = new PulseView(context);
        addView(art, new LayoutParams(-1, -1));
        addView(pulse, new LayoutParams(-1, -1));
        setVisibility(GONE);
    }

    public void sensor(Rect displayBounds) {
        int[] pos = new int[2];
        getLocationOnScreen(pos);
        RectF r = new RectF(displayBounds);
        r.offset(-pos[0], -pos[1]);
        float extra = 24 * getResources().getDisplayMetrics().density;
        r.inset(-extra, -extra);
        hole.reset();
        hole.addOval(r, Path.Direction.CW);
        invalidate();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        return false;
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        int save = canvas.save();
        canvas.clipOutPath(hole);
        super.dispatchDraw(canvas);
        canvas.restoreToCount(save);
    }
}
