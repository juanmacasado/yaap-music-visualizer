// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class LevelSmootherTest {
    private static LevelSmoother smoother(int bars) {
        LevelSmoother s = new LevelSmoother();
        s.resize(bars);
        return s;
    }

    @Test
    public void barsRiseFastAndFallSlowly() {
        LevelSmoother s = smoother(1);
        s.accept(new float[] {1}, 0);
        s.step(0, .1f); // more than two attack constants
        float risen = s.levels()[0];
        assertTrue(risen > .85f);
        s.accept(new float[] {0}, 100);
        s.step(100, .1f);
        assertTrue("falls less than half in 0.1 s", s.levels()[0] > risen * .5f);
    }

    @Test
    public void silenceDropsTheTargetAndStopsMoving() {
        LevelSmoother s = smoother(2);
        s.accept(new float[] {1, 1}, 0);
        assertTrue(s.step(0, 1f / 30));
        long t = LevelSmoother.SILENCE_MS + 1;
        for (int i = 0; i < 200; i++, t += 33) s.step(t, .033f);
        assertEquals(0f, s.levels()[0], 0f);
        assertFalse(s.step(t, .033f));
    }

    @Test
    public void framesWithAnotherBandCountAreIgnored() {
        LevelSmoother s = smoother(4);
        assertFalse(s.accept(new float[3], 0));
        s.resize(3);
        assertTrue(s.accept(new float[3], 0));
    }

    @Test
    public void noFrameYetMeansSilence() {
        LevelSmoother s = smoother(3);
        assertFalse(s.step(10_000, .033f));
    }
}
