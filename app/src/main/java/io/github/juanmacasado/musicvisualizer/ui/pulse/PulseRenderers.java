// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui.pulse;

import io.github.juanmacasado.musicvisualizer.core.PulseStyleId;

/**
 * Creates the renderer for a style. The styles follow the Pulse visualizer of AxionAOSP, crDroid
 * and Lunaris AOSP (Apache-2.0), rewritten for this module; see NOTICE.
 */
public final class PulseRenderers {
    private PulseRenderers() {}

    public static PulseRenderer create(PulseStyleId style) {
        return switch (style) {
            case FADING_BLOCKS -> new FadingBlocksRenderer();
            case NEON -> new NeonRenderer();
            case METER -> new MeterRenderer();
            case MINIMAL_WAVE -> new MinimalWaveRenderer();
            case SPARKLES -> new SparklesRenderer();
            case MATRIX -> new MatrixRenderer();
            case PARTICLES -> new ParticlesRenderer();
            case WAVEFORM -> new WaveformRenderer();
            default -> new SolidBarsRenderer();
        };
    }
}
