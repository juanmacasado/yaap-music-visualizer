// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class BassBeatDetectorTest {
    /** A 1024-byte frame whose bass bins all have magnitude {@code bass}. */
    private static byte[] frame(int bass) {
        byte[] fft = new byte[1024];
        for (int bin = 1; bin <= BassBeatDetector.BASS_BINS; bin++) fft[2 * bin] = (byte) bass;
        return fft;
    }

    private static int beats(BassBeatDetector d, int[] bass, long stepMs) {
        int count = 0;
        for (int i = 0; i < bass.length; i++) if (d.onFrame(frame(bass[i]), i * stepMs)) count++;
        return count;
    }

    @Test
    public void steadyBassNeverFires() {
        int[] steady = new int[100];
        java.util.Arrays.fill(steady, 60);
        assertEquals(0, beats(new BassBeatDetector(), steady, 50));
    }

    @Test
    public void aKickAfterQuietBassFires() {
        BassBeatDetector d = new BassBeatDetector();
        for (int i = 0; i < 20; i++) assertFalse(d.onFrame(frame(20), i * 50));
        assertTrue(d.onFrame(frame(90), 1000));
    }

    @Test
    public void quietRisesStayBelowTheFloor() {
        BassBeatDetector d = new BassBeatDetector();
        for (int i = 0; i < 20; i++) d.onFrame(frame(2), i * 50);
        assertFalse("tripled but still under the floor", d.onFrame(frame(15), 1000));
    }

    @Test
    public void cooldownSpacesTheBeats() {
        BassBeatDetector d = new BassBeatDetector();
        for (int i = 0; i < 20; i++) d.onFrame(frame(10), i * 50);
        assertTrue(d.onFrame(frame(100), 1000));
        for (int i = 0; i < 5; i++) d.onFrame(frame(10), 1001 + i);
        assertFalse(
                "within the cooldown",
                d.onFrame(frame(120), 1000 + BassBeatDetector.COOLDOWN_MS - 1));
    }

    @Test
    public void alternatingKicksFireRepeatedly() {
        int[] music = new int[40];
        for (int i = 0; i < music.length; i++) music[i] = i % 8 == 0 ? 110 : 15;
        int count = beats(new BassBeatDetector(), music, 50); // a kick every 400 ms
        assertTrue("beats: " + count, count >= 4);
    }

    @Test
    public void shortFramesAndResetAreSafe() {
        BassBeatDetector d = new BassBeatDetector();
        assertFalse(d.onFrame(new byte[10], 0));
        assertFalse(d.onFrame(null, 0));
        d.onFrame(frame(10), 0);
        d.reset();
        assertFalse("first frame after reset only primes", d.onFrame(frame(120), 10));
    }
}
