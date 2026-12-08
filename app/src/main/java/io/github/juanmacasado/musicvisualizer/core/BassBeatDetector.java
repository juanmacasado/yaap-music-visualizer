// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/**
 * Detects bass beats in Android Visualizer FFT frames: a beat is a sudden rise of the low bins over
 * their recent average. Follows the bass haptics of the crDroid Pulse visualizer (Apache-2.0); see
 * NOTICE. Not thread-safe; use from the capture thread.
 */
public final class BassBeatDetector {
    /** Bins 1 to 8: about 45 to 375 Hz with a 1024-byte capture at 48 kHz. */
    static final int BASS_BINS = 8;

    static final long COOLDOWN_MS = 220;
    static final float SPIKE_RATIO = 1.42f, FLOOR = 18f, KEEP = .88f;

    private float average;
    private boolean primed;
    private long lastBeat = Long.MIN_VALUE;

    /** Returns true when this frame is a beat that should vibrate. */
    public boolean onFrame(byte[] fft, long nowMs) {
        if (fft == null || fft.length < 2 * (BASS_BINS + 1)) return false;
        float sum = 0;
        for (int bin = 1; bin <= BASS_BINS; bin++) {
            sum += (float) Math.hypot(fft[2 * bin], fft[2 * bin + 1]);
        }
        float mean = sum / BASS_BINS;
        if (!primed) {
            average = mean;
            primed = true;
            return false;
        }
        float previous = average;
        average = previous * KEEP + mean * (1 - KEEP);
        if (lastBeat != Long.MIN_VALUE && nowMs - lastBeat < COOLDOWN_MS) return false;
        if (mean > previous * SPIKE_RATIO && mean > FLOOR) {
            lastBeat = nowMs;
            return true;
        }
        return false;
    }

    public void reset() {
        average = 0;
        primed = false;
        lastBeat = Long.MIN_VALUE;
    }
}
