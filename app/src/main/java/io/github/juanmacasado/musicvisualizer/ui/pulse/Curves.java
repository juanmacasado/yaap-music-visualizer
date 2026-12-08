// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Path;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;

final class Curves {
    private Curves() {}

    /**
     * Rebuilds {@code path} as a smooth curve through the bar tops, from the left edge to the right
     * edge; when {@code closed}, it also closes along the baseline to form a filled area.
     */
    static void smooth(Path path, PulseLayout l, float[] levels, boolean closed) {
        path.reset();
        if (closed) {
            path.moveTo(0, l.baseline);
            path.lineTo(0, l.top(levels[0]));
        } else {
            path.moveTo(0, l.top(levels[0]));
        }
        float px = l.center(0), py = l.top(levels[0]);
        path.lineTo(px, py);
        for (int i = 1; i < l.count; i++) {
            float x = l.center(i), y = l.top(levels[i]);
            path.quadTo(px, py, (px + x) / 2, (py + y) / 2);
            px = x;
            py = y;
        }
        path.lineTo(px, py);
        path.lineTo(l.width, py);
        if (closed) {
            path.lineTo(l.width, l.baseline);
            path.close();
        }
    }
}
