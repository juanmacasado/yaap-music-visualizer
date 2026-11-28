// SPDX-License-Identifier: GPL-3.0-only
package dev.yaap.musicenhancer.core;

/** Android Visualizer packed signed FFT: [DC, Nyquist, Re1, Im1, ...]. */
public final class FftBands {
    private FftBands() {}
    public static float[] compute(byte[] fft, int samplingMilliHz, int count, float gain) {
        if (count < 8 || count > 96) throw new IllegalArgumentException("bands");
        float[] result = new float[count];
        if (fft == null || fft.length < 16 || (fft.length & 1) != 0 || samplingMilliHz <= 0) return result;
        if (!Float.isFinite(gain)) gain=1f;
        gain=Math.max(.25f, Math.min(4f, gain));
        double hz=samplingMilliHz/1000.0, binHz=hz/fft.length;
        double low=Math.max(40.0, binHz), high=Math.min(16000.0, hz/2.0);
        if (high <= low) return result;
        int maxBin=fft.length/2-1;
        for (int band=0; band<count; band++) {
            int start=Math.max(1, Math.min(maxBin, (int)Math.floor(low*Math.pow(high/low, band/(double)count)/binHz)));
            int end=Math.max(start+1, Math.min(maxBin+1, (int)Math.ceil(low*Math.pow(high/low, (band+1.0)/count)/binHz)));
            double peak=0;
            for (int k=start; k<end; k++) {
                int re=fft[2*k], im=fft[2*k+1];
                peak=Math.max(peak, Math.hypot(re, im));
            }
            double db=20*Math.log10(Math.max(1e-9, peak/181.01933598));
            result[band]=(float)Math.max(0, Math.min(1, ((db+48)/48)*gain));
        }
        return result;
    }
}
