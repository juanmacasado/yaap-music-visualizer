// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import io.github.juanmacasado.musicvisualizer.material.hct.Hct;
import io.github.juanmacasado.musicvisualizer.material.utils.ColorUtils;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.Test;

public final class AlbumAccentTest {
    private static final int RED = 0xffd32f2f,
            BLUE = 0xff1e40c8,
            GRAY = 0xff7a7a7a,
            PINK = 0xffe08aa8;

    private static Map<Integer, Integer> population(int... colorAndCount) {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < colorAndCount.length; i += 2)
            map.put(colorAndCount[i], colorAndCount[i + 1]);
        return map;
    }

    @Test
    public void accentIsTheLightToneOfTheSeedHue() {
        int accent = AlbumAccent.fromPopulation(population(BLUE, 100));
        assertEquals("tone 90", 90, ColorUtils.lstarFromArgb(accent), .5);
        assertEquals("hue kept", Hct.fromInt(BLUE).getHue(), Hct.fromInt(accent).getHue(), 2);
        assertEquals(0xff, accent >>> 24);
    }

    @Test
    public void aColorfulColorBeatsASlightlyMoreFrequentGray() {
        // Gray: 0.7*100*0.55 - 0.1*48 ≈ 33.7. Red, chroma > 100: 0.7*100*0.45 + 0.3*(chroma - 48) >
        // 40.
        assertEquals(RED, AlbumAccent.seed(population(GRAY, 55, RED, 45)));
    }

    @Test
    public void aMostlyGrayImageKeepsItsGray() {
        assertEquals(GRAY, AlbumAccent.seed(population(GRAY, 95, RED, 5)));
    }

    @Test
    public void nearbyHuesAddUp() {
        int pinkish = 0xffe090b0;
        // Two pinks in the same hue window outweigh a single, more frequent blue.
        int seed = AlbumAccent.seed(population(BLUE, 40, PINK, 30, pinkish, 30));
        assertTrue("picked a pink", seed == PINK || seed == pinkish);
    }

    @Test
    public void orderDoesNotMatter() {
        assertEquals(
                AlbumAccent.seed(population(BLUE, 50, RED, 50)),
                AlbumAccent.seed(population(RED, 50, BLUE, 50)));
    }

    @Test
    public void emptyOrUncountedImagesFallBack() {
        assertEquals(AlbumAccent.GOOGLE_BLUE, AlbumAccent.seed(Map.of()));
        assertEquals("trust colorful colors", RED, AlbumAccent.seed(population(GRAY, 0, RED, 0)));
        assertEquals(AlbumAccent.GOOGLE_BLUE, AlbumAccent.seed(population(GRAY, 0)));
    }

    @Test
    public void scoreMatchesAosp() {
        assertEquals(0.7 * 100 * .5 + 0.3 * (60 - 48), AlbumAccent.score(60, .5), 1e-9);
        assertEquals(0.7 * 100 * .5 + 0.1 * (20 - 48), AlbumAccent.score(20, .5), 1e-9);
    }
}
