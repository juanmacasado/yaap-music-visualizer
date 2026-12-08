// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;
import java.util.Random;

/** Sparks that shoot up from the bar tops, louder bars sending more, brighter and faster ones. */
final class SparklesRenderer implements PulseRenderer {
    private static final int POOL = 320;

    /** Sparks per second from a bar at full level. */
    private static final float EMIT_PER_SECOND = 24;

    private static final float FADE_PER_SECOND = 1.4f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final float[] x = new float[POOL], y = new float[POOL], vx = new float[POOL];
    private final float[] vy = new float[POOL], size = new float[POOL], life = new float[POOL];
    private int alive;

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        float d = l.density;
        for (int i = 0; i < l.count; i++) {
            float energy = frame.levels[i];
            if (energy <= 0) continue;
            float emit = energy * EMIT_PER_SECOND * frame.dt;
            int n = (int) emit + (random.nextFloat() < emit - (int) emit ? 1 : 0);
            for (int k = 0; k < n && alive < POOL; k++) spawn(l, i, energy);
        }
        float ceiling = l.baseline - l.maxHeight * 1.3f;
        int baseAlpha = frame.color >>> 24;
        for (int p = 0; p < alive; p++) {
            vy[p] -= 6 * d * frame.dt; // a gentle lift
            x[p] += vx[p] * frame.dt;
            y[p] += vy[p] * frame.dt;
            life[p] -= FADE_PER_SECOND * frame.dt;
            if (life[p] <= 0 || y[p] < ceiling || x[p] < 0 || x[p] > l.width) {
                remove(p--);
                continue;
            }
            int a = (int) (baseAlpha * Math.min(1, life[p]));
            float tail = Math.min(10 * d, -vy[p] * .03f);
            paint.setColor(Colors.withAlpha(frame.color, a * 3 / 5));
            canvas.drawRect(x[p] - size[p] * .35f, y[p], x[p] + size[p] * .35f, y[p] + tail, paint);
            paint.setColor(Colors.withAlpha(frame.color, a / 4));
            canvas.drawCircle(x[p], y[p], size[p] * 2, paint);
            paint.setColor(Colors.withAlpha(frame.color, a));
            canvas.drawCircle(x[p], y[p], size[p], paint);
        }
        return alive > 0;
    }

    private void spawn(PulseLayout l, int bar, float energy) {
        float d = l.density;
        int p = alive++;
        x[p] = l.center(bar) + (random.nextFloat() - .5f) * l.cell * .9f;
        y[p] = l.top(energy);
        vx[p] = (random.nextFloat() - .5f) * (15 + 20 * energy) * d;
        vy[p] = -(20 + 70 * energy) * d * (.6f + .8f * random.nextFloat());
        size[p] = (.8f + 1.2f * energy) * d * (.7f + .6f * random.nextFloat());
        life[p] = .65f + .7f * energy;
    }

    /** Moves the last spark into slot {@code p}. */
    private void remove(int p) {
        int last = --alive;
        x[p] = x[last];
        y[p] = y[last];
        vx[p] = vx[last];
        vy[p] = vy[last];
        size[p] = size[last];
        life[p] = life[last];
    }

    @Override
    public void reset() {
        alive = 0;
    }
}
