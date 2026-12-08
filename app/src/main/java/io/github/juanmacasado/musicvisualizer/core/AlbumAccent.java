// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import io.github.juanmacasado.musicvisualizer.material.hct.Hct;
import java.util.Map;

/**
 * The album color SystemUI's media player uses: Material You picks a seed color from the artwork
 * and takes the light tone of its primary palette ({@code accent1} shade 100, HCT tone 90). This is
 * the color of the player's play and pause button.
 *
 * <p>The seed selection follows {@code ColorScheme.getSeedColors} of AOSP SystemUI (Apache-2.0) for
 * the content style, which does not filter colors; see NOTICE. Plain Java, so it is unit tested.
 */
public final class AlbumAccent {
    /** AOSP's fallback seed when an image has no usable colors. */
    static final int GOOGLE_BLUE = 0xff1b6ef3;

    static final double TONE = 90, ACCENT1_CHROMA = 48, MIN_CHROMA = 5;
    private static final int HUE_WINDOW = 15;

    private AlbumAccent() {}

    /**
     * @param population the image's colors and how many pixels each covers, as {@code
     *     WallpaperColors.getAllColors()} returns them
     */
    public static int fromPopulation(Map<Integer, Integer> population) {
        Hct seed = Hct.fromInt(seed(population));
        return Hct.from(seed.getHue(), seed.getChroma(), TONE).toInt();
    }

    /** The highest-scoring color: frequent hues and colorful colors score higher. */
    static int seed(Map<Integer, Integer> population) {
        double total = 0;
        for (int count : population.values()) total += count;
        if (population.isEmpty()) return GOOGLE_BLUE;
        if (total <= 0) {
            // No quantization counts: trust any colorful color, as AOSP does.
            for (int color : population.keySet()) {
                if (Hct.fromInt(color).getChroma() >= MIN_CHROMA) return color;
            }
            return GOOGLE_BLUE;
        }
        double[] hueProportion = new double[360];
        for (Map.Entry<Integer, Integer> entry : population.entrySet()) {
            hueProportion[hueIndex(Hct.fromInt(entry.getKey()))] += entry.getValue() / total;
        }
        int best = GOOGLE_BLUE;
        double bestScore = Double.NEGATIVE_INFINITY;
        int bestCount = -1;
        for (Map.Entry<Integer, Integer> entry : population.entrySet()) {
            Hct hct = Hct.fromInt(entry.getKey());
            int hue = hueIndex(hct);
            double nearby = 0;
            for (int d = -HUE_WINDOW; d <= HUE_WINDOW; d++)
                nearby += hueProportion[Math.floorMod(hue + d, 360)];
            double score = score(hct.getChroma(), nearby);
            // Ties keep the more frequent color, so the result does not depend on map order.
            if (score > bestScore || (score == bestScore && entry.getValue() > bestCount)) {
                best = entry.getKey();
                bestScore = score;
                bestCount = entry.getValue();
            }
        }
        return best;
    }

    static double score(double chroma, double hueProportion) {
        double proportionScore = 0.7 * 100 * hueProportion;
        double chromaScore =
                chroma < ACCENT1_CHROMA
                        ? 0.1 * (chroma - ACCENT1_CHROMA)
                        : 0.3 * (chroma - ACCENT1_CHROMA);
        return chromaScore + proportionScore;
    }

    private static int hueIndex(Hct hct) {
        return Math.floorMod((int) Math.round(hct.getHue()), 360);
    }
}
