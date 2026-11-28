// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

public final class FftBandsTest {
    private static void assertSilent(float[] bands) {
        for (float value : bands) assertEquals(0f, value, 0f);
    }

    private static void assertNormalized(float[] bands) {
        for (float value : bands)
            assertTrue(value + " out of range", Float.isFinite(value) && value >= 0 && value <= 1);
    }

    @Test
    public void silenceAndDcProduceNoBars() {
        assertSilent(FftBands.compute(new byte[1024], 44100000, 32, 1));
        byte[] dc = new byte[1024];
        dc[0] = 127;
        dc[1] = -128;
        assertSilent(FftBands.compute(dc, 44100000, 32, 1));
    }

    @Test
    public void aToneLightsALocalizedBand() {
        byte[] tone = new byte[1024];
        tone[2 * 23] = -128;
        tone[2 * 23 + 1] = 127;
        float[] spectrum = FftBands.compute(tone, 44100000, 32, 1);
        assertNormalized(spectrum);
        int peaks = 0;
        for (float value : spectrum) if (value > 0) peaks++;
        assertTrue(peaks > 0 && peaks <= 3);
    }

    @Test
    public void signedValuesAreSymmetric() {
        byte[] positive = new byte[1024], negative = new byte[1024];
        positive[46] = 80;
        positive[47] = 40;
        negative[46] = -80;
        negative[47] = -40;
        assertArrayEquals(
                FftBands.compute(positive, 48000000, 32, 1),
                FftBands.compute(negative, 48000000, 32, 1),
                0f);
    }

    @Test
    public void randomFramesStayBoundedAcrossRates() {
        for (int count : new int[] {8, 16, 32, 64, 96}) {
            for (int rate : new int[] {8000000, 44100000, 48000000, 192000000}) {
                byte[] random = new byte[1024];
                new Random(count + rate).nextBytes(random);
                float[] result = FftBands.compute(random, rate, count, Float.NaN);
                assertEquals(count, result.length);
                assertNormalized(result);
            }
        }
    }

    @Test
    public void invalidInputYieldsSilenceOrIsRejected() {
        byte[] tone = new byte[1024];
        tone[46] = 100;
        assertSilent(FftBands.compute(null, 44100000, 32, 1));
        assertSilent(FftBands.compute(new byte[17], 44100000, 32, 1));
        assertSilent(FftBands.compute(tone, 0, 32, 1));
        assertSilent(FftBands.compute(tone, 1000, 32, 1));
        assertThrows(IllegalArgumentException.class, () -> FftBands.compute(tone, 44100000, 0, 1));
    }

    @Test
    public void everyBandReadsItsOwnBins() {
        // Visualizer captures are at most 1024 bytes here.
        for (int count = 8; count <= 96; count++) {
            for (int rate : new int[] {44100000, 48000000, 96000000, 192000000}) {
                int[] edges = FftBands.edges(1024, rate, count);
                assertNotNull(edges);
                assertEquals(count + 1, edges.length);
                assertTrue("skips DC and Nyquist", edges[0] >= 1 && edges[count] <= 512);
                for (int i = 0; i < count; i++) {
                    assertTrue(
                            "band " + i + " of " + count + " at " + rate, edges[i] < edges[i + 1]);
                }
            }
        }
    }

    @Test
    public void oneBinLightsOneBand() {
        for (int bin = 1; bin < 40; bin++) {
            byte[] tone = new byte[1024];
            tone[2 * bin] = 100;
            int lit = 0;
            for (float value : FftBands.compute(tone, 48000000, 96, 1)) if (value > 0) lit++;
            assertTrue("bin " + bin, lit <= 1);
        }
    }

    @Test
    public void shortFramesStayOrderedAndBounded() {
        int[] tight = FftBands.edges(64, 48000000, 96);
        assertNotNull(tight);
        for (int i = 0; i < 96; i++) assertTrue(tight[i] <= tight[i + 1] && tight[i + 1] <= 32);
        byte[] random = new byte[64];
        new Random(7).nextBytes(random);
        assertNormalized(FftBands.compute(random, tight, 1));
        assertSilent(FftBands.compute(new byte[32], FftBands.edges(1024, 48000000, 32), 1));
    }
}
