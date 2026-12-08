// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import java.util.Arrays;

/**
 * Smooths FFT bands into bar levels from 0 to 1: bars rise fast and fall slowly, and drop to zero
 * when no audio frame arrives for half a second. Not thread-safe; use from the UI thread.
 */
public final class LevelSmoother {
    static final float ATTACK_SECONDS = .045f, RELEASE_SECONDS = .22f;
    static final long SILENCE_MS = 500;
    private static final float EPSILON = .002f;

    private float[] target = new float[0], levels = new float[0];
    private long lastData = Long.MIN_VALUE;

    public void resize(int count) {
        if (target.length == count) return;
        target = new float[count];
        levels = new float[count];
    }

    /** Takes a new audio frame; frames with another band count are ignored. */
    public boolean accept(float[] bands, long nowMs) {
        if (bands.length != target.length) return false;
        System.arraycopy(bands, 0, target, 0, bands.length);
        lastData = nowMs;
        return true;
    }

    /** Advances the levels by {@code dtSeconds}; returns whether any bar is still moving. */
    public boolean step(long nowMs, float dtSeconds) {
        if (lastData == Long.MIN_VALUE || nowMs - lastData > SILENCE_MS) Arrays.fill(target, 0);
        boolean moving = false;
        for (int i = 0; i < levels.length; i++) {
            float tau = target[i] > levels[i] ? ATTACK_SECONDS : RELEASE_SECONDS;
            levels[i] += (target[i] - levels[i]) * (1 - (float) Math.exp(-dtSeconds / tau));
            if (levels[i] < EPSILON && target[i] == 0) levels[i] = 0;
            moving |= Math.abs(levels[i] - target[i]) > EPSILON || target[i] > EPSILON;
        }
        return moving;
    }

    /** The current levels; the array is reused between frames. */
    public float[] levels() {
        return levels;
    }

    public void clear() {
        Arrays.fill(target, 0);
        Arrays.fill(levels, 0);
        lastData = Long.MIN_VALUE;
    }
}
