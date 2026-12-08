// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import android.graphics.Canvas;
import android.graphics.Paint;
import io.github.juanmacasado.musicvisualizer.core.PulseLayout;
import java.util.Random;

/**
 * Glowing particles that float inside the Pulse band. Each particle follows the bass, the mids or
 * the treble: bass kicks it up, mids shake it and treble speeds it up.
 */
final class ParticlesRenderer implements PulseRenderer {
    private static final int MAX = 140;
    private static final float GATE = .08f;

    /** Particles per second at full intensity. */
    private static final float SPAWN_PER_SECOND = 90;

    /** Physics constants per frame at 60 fps, in dp; scaled by the real frame time. */
    private static final float GRAVITY = .012f, DAMPING = .99f, LIFE_PER_FRAME = .012f;

    private static final int BASS = 1, MID = 2, TREBLE = 4;
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG),
            trail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final float[] x = new float[MAX], y = new float[MAX], vx = new float[MAX];
    private final float[] vy = new float[MAX], size = new float[MAX], life = new float[MAX];
    private final int[] bands = new int[MAX];
    private int alive;

    ParticlesRenderer() {
        trail.setStyle(Paint.Style.STROKE);
        trail.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    public boolean draw(Canvas canvas, PulseFrame frame) {
        PulseLayout l = frame.layout;
        float d = l.density, k = frame.dt * 60;
        int n = l.count, bassEnd = Math.max(1, n / 4), midEnd = Math.max(bassEnd + 1, n * 3 / 4);
        float bass = mean(frame.levels, 0, bassEnd), mid = mean(frame.levels, bassEnd, midEnd);
        float treble = mean(frame.levels, midEnd, n);
        float intensity = (bass + mid + treble) / 3;
        if (intensity > GATE) {
            float spawn = intensity * SPAWN_PER_SECOND * frame.dt;
            int count = (int) spawn + (random.nextFloat() < spawn - (int) spawn ? 1 : 0);
            for (int i = 0; i < count && alive < MAX; i++) spawn(l);
        }
        float top = l.baseline - l.maxHeight, damping = (float) Math.pow(DAMPING, k);
        for (int p = 0; p < alive; p++) {
            vy[p] += GRAVITY * d * k;
            if ((bands[p] & BASS) != 0 && bass > GATE) {
                vy[p] -= bass * .6f * d * k;
                vx[p] += (random.nextFloat() - .5f) * bass * .3f * d * k;
            }
            if ((bands[p] & MID) != 0 && mid > GATE) {
                vx[p] += (random.nextFloat() - .5f) * mid * .3f * d * k;
                vy[p] += (random.nextFloat() - .5f) * mid * .3f * d * k;
            }
            if ((bands[p] & TREBLE) != 0 && treble > GATE) {
                float boost = (float) Math.pow(1 + .1f * treble, k);
                vx[p] *= boost;
                vy[p] *= boost;
            }
            vx[p] *= damping;
            vy[p] *= damping;
            x[p] += vx[p] * k;
            y[p] += vy[p] * k;
            life[p] -= LIFE_PER_FRAME * k;
            if (x[p] < 0 || x[p] > l.width) {
                vx[p] *= -.8f;
                x[p] = Math.max(0, Math.min(l.width, x[p]));
            }
            if (y[p] < top || y[p] > l.baseline) {
                vy[p] *= -.8f;
                y[p] = Math.max(top, Math.min(l.baseline, y[p]));
            }
            if (life[p] <= 0) remove(p--);
        }
        trail.setStrokeWidth(1.5f * d);
        for (int p = 0; p < alive; p++) {
            int color = tint(frame.color, bands[p]), a = (int) (255 * life[p]);
            float speed = (float) Math.hypot(vx[p], vy[p]);
            if (speed > .2f * d) {
                float len = Math.min(10 * d, speed * 4);
                trail.setColor(Colors.withAlpha(color, Math.min(0xc0, a / 2)));
                canvas.drawLine(
                        x[p], y[p], x[p] - vx[p] / speed * len, y[p] - vy[p] / speed * len, trail);
            }
            dot.setColor(Colors.withAlpha(color, a / 5));
            canvas.drawCircle(x[p], y[p], size[p] * 1.9f, dot);
            dot.setColor(Colors.withAlpha(color, a / 2));
            canvas.drawCircle(x[p], y[p], size[p] * 1.3f, dot);
            dot.setColor(Colors.withAlpha(color, a));
            canvas.drawCircle(x[p], y[p], size[p], dot);
        }
        return alive > 0;
    }

    private void spawn(PulseLayout l) {
        float d = l.density;
        int p = alive++;
        x[p] = random.nextFloat() * l.width;
        y[p] = l.baseline - random.nextFloat() * l.maxHeight;
        vx[p] = (random.nextFloat() - .5f) * 1.4f * d;
        vy[p] = (random.nextFloat() - .5f) * 1.4f * d;
        size[p] = (1.2f + .6f * random.nextFloat()) * d;
        life[p] = 1;
        int mask = 0;
        if (random.nextFloat() < .3f) mask |= BASS;
        if (random.nextFloat() < .4f) mask |= MID;
        if (random.nextFloat() < .3f) mask |= TREBLE;
        bands[p] = mask;
    }

    private void remove(int p) {
        int last = --alive;
        x[p] = x[last];
        y[p] = y[last];
        vx[p] = vx[last];
        vy[p] = vy[last];
        size[p] = size[last];
        life[p] = life[last];
        bands[p] = bands[last];
    }

    /** Bass particles lean warm, treble ones cool, mid ones green. */
    private static int tint(int color, int mask) {
        if ((mask & BASS) != 0) return Colors.shift(color, 50, 0, -30);
        if ((mask & MID) != 0) return Colors.shift(color, 0, 30, 0);
        if ((mask & TREBLE) != 0) return Colors.shift(color, -30, 0, 50);
        return color;
    }

    private static float mean(float[] levels, int from, int to) {
        if (to <= from) return 0;
        float sum = 0;
        for (int i = from; i < to; i++) sum += levels[i];
        return Math.min(1, sum / (to - from) * 1.5f);
    }

    @Override
    public void reset() {
        alive = 0;
    }
}
