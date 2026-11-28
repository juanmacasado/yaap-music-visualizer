// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** Android Visualizer packed signed FFT: [DC, Nyquist, Re1, Im1, ...]. */
public final class FftBands {
    private static final double LOW_HZ = 40.0, HIGH_HZ = 16000.0;
    private static final double FULL_SCALE =
            181.01933598; // |(-128, 127)|, the largest packed magnitude
    private static final double FLOOR_DB = 48.0;

    private FftBands() {}

    /**
     * Log-spaced bin edges for {@code count} bands; band {@code i} reads bins {@code [edges[i],
     * edges[i + 1])}. Bands never share a bin, and each band gets at least one bin while the frame
     * has enough of them, so low bars never repeat their neighbour.
     *
     * @return {@code count + 1} non-decreasing edges, or {@code null} if the frame cannot be mapped
     */
    public static int[] edges(int fftLength, int samplingMilliHz, int count) {
        checkCount(count);
        if (fftLength < 16 || (fftLength & 1) != 0 || samplingMilliHz <= 0) return null;
        double hz = samplingMilliHz / 1000.0, binHz = hz / fftLength;
        double low = Math.max(LOW_HZ, binHz), high = Math.min(HIGH_HZ, hz / 2.0);
        if (high <= low) return null;
        // Bin 0 is DC and bin n/2 is Nyquist; both are excluded.
        int firstBin = 1, endBin = fftLength / 2;
        int[] edges = new int[count + 1];
        edges[0] = Math.max(firstBin, Math.min(endBin - 1, (int) Math.floor(low / binHz)));
        for (int band = 1; band <= count; band++) {
            int ideal = (int) Math.ceil(low * Math.pow(high / low, band / (double) count) / binHz);
            edges[band] = Math.min(endBin, Math.max(edges[band - 1] + 1, ideal));
        }
        return edges;
    }

    public static float[] compute(byte[] fft, int samplingMilliHz, int count, float gain) {
        checkCount(count);
        int[] edges = fft == null ? null : edges(fft.length, samplingMilliHz, count);
        return edges == null ? new float[count] : compute(fft, edges, gain);
    }

    /** Uses edges from {@link #edges}; a frame too short for them yields silence. */
    public static float[] compute(byte[] fft, int[] edges, float gain) {
        float[] result = new float[edges.length - 1];
        if (fft == null || (fft.length & 1) != 0 || edges[edges.length - 1] > fft.length / 2)
            return result;
        if (!Float.isFinite(gain)) gain = 1f;
        gain = Math.max(.25f, Math.min(4f, gain));
        for (int band = 0; band < result.length; band++) {
            double peak = 0;
            for (int k = edges[band]; k < edges[band + 1]; k++) {
                peak = Math.max(peak, Math.hypot(fft[2 * k], fft[2 * k + 1]));
            }
            double db = 20 * Math.log10(Math.max(1e-9, peak / FULL_SCALE));
            result[band] = (float) Math.max(0, Math.min(1, ((db + FLOOR_DB) / FLOOR_DB) * gain));
        }
        return result;
    }

    private static void checkCount(int count) {
        if (count < Options.BARS.min() || count > Options.BARS.max()) {
            throw new IllegalArgumentException("bands");
        }
    }
}
