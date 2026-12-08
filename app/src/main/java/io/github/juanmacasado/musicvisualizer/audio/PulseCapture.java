// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.audio;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.audiofx.Visualizer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import io.github.juanmacasado.musicvisualizer.core.BassBeatDetector;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.core.FftBands;
import io.github.juanmacasado.musicvisualizer.core.HapticsMode;
import io.github.juanmacasado.musicvisualizer.core.Options;
import io.github.juanmacasado.musicvisualizer.core.RetryGate;
import io.github.juanmacasado.musicvisualizer.log.ModuleLog;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Session 0 output FFT, never microphone PCM. All native calls are serialized on one looper.
 *
 * <p>{@link #stop} pauses capture and keeps this object, including the retry delay after a failure.
 * {@link #close} releases the thread and the audio observer.
 */
public final class PulseCapture {

    public interface Listener {
        void onBands(float[] bands);
    }

    private final Handler main;
    private final Context context;
    private final AudioManager manager;
    private final AudioManager.AudioPlaybackCallback playbackCallback;
    private final Runnable retarget;
    private Options activeOptions;
    private String player = "";
    private boolean preferSession, watching;
    private int routeSignature;
    private final Listener listener;
    private final HandlerThread thread = new HandlerThread(Constants.threadName("fft"));
    private final Handler audio;

    private record Frame(long generation, float[] bands) {}

    private final AtomicReference<Frame> latest = new AtomicReference<>();
    private final AtomicBoolean posted = new AtomicBoolean();
    private Visualizer visualizer; // audio looper only
    private volatile boolean requested, closed;
    private volatile long generation;
    private final RetryGate retry =
            new RetryGate(30000); // main only; bounded retries after errors/no signal
    private int goodFrames; // audio looper only
    private long lastFrame;
    private int[] edges; // audio looper only, cached per frame layout
    private int edgesLength, edgesRate, edgesCount;
    private int bars, fps;
    private HapticsMode haptics = HapticsMode.OFF;
    private final BassBeatDetector beats = new BassBeatDetector(); // audio looper only
    private final Vibrator vibrator;
    private final VibrationEffect tick =
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK);
    // Media usage: the system "Media vibration" switch turns these off.
    private final VibrationAttributes media =
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA);
    private float gain;

    public PulseCapture(Context context, Handler main, Listener listener) {
        this.context = context;
        this.main = main;
        this.listener = listener;
        manager = context.getSystemService(AudioManager.class);
        vibrator = context.getSystemService(Vibrator.class);
        deliver =
                () -> {
                    Frame frame = latest.getAndSet(null);
                    posted.set(false);
                    if (!closed && requested && frame != null && frame.generation() == generation)
                        listener.onBands(frame.bands());
                };
        thread.start();
        audio = new Handler(thread.getLooper());
        retarget =
                () -> {
                    if (!closed && requested && activeOptions != null) {
                        Options value = activeOptions;
                        String pkg = player;
                        stop();
                        start(value, pkg);
                    }
                };
        playbackCallback =
                new AudioManager.AudioPlaybackCallback() {
                    @Override
                    public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
                        int signature = configs.toString().hashCode();
                        if (signature == routeSignature) return;
                        routeSignature = signature;
                        main.removeCallbacks(retarget);
                        if (!closed) main.postDelayed(retarget, 250);
                    }
                };
        if (manager != null)
            try {
                manager.registerAudioPlaybackCallback(playbackCallback, main);
                watching = true;
            } catch (RuntimeException e) {
                ModuleLog.w("Audio route observer unavailable");
            }
    }

    private final Runnable deliver;

    public void start(Options options, String packageName) {
        if (closed) return;
        if (requested
                && bars == options.bars
                && fps == options.fps
                && gain == options.gain
                && preferSession == options.preferPlayerSession
                && haptics == options.haptics
                && player.equals(packageName)) return;
        if (!retry.allows(SystemClock.uptimeMillis())) return;
        stop();
        requested = true;
        bars = options.bars;
        fps = options.fps;
        gain = options.gain;
        preferSession = options.preferPlayerSession;
        haptics = options.haptics;
        player = packageName;
        activeOptions = options;
        long token = ++generation;
        audio.post(() -> {
            int session =
                    options.preferPlayerSession ? SessionResolver.select(context, packageName) : 0;
            open(token, options, session);
        });
    }

    private void open(long token, Options options, int session) {
        if (closed || token != generation || !requested) return;
        release();
        Visualizer candidate = null;
        try {
            candidate = new Visualizer(session);
            check(candidate.setEnabled(false));
            int[] sizes = Visualizer.getCaptureSizeRange();
            int size = sizes[1];
            while (size > 1024 && size / 2 >= sizes[0]) size /= 2;
            check(candidate.setCaptureSize(size));
            check(candidate.setScalingMode(Visualizer.SCALING_MODE_NORMALIZED));
            goodFrames = 0;
            lastFrame = 0;
            beats.reset();
            check(
                    candidate.setDataCaptureListener(
                            new Visualizer.OnDataCaptureListener() {
                                @Override
                                public void onWaveFormDataCapture(
                                        Visualizer v, byte[] data, int rate) {}

                                @Override
                                public void onFftDataCapture(Visualizer v, byte[] data, int rate) {
                                    if (closed || token != generation || !requested) return;
                                    long now = SystemClock.uptimeMillis();
                                    if (options.haptics != HapticsMode.OFF
                                            && beats.onFrame(data, now)) vibrate();
                                    if (now - lastFrame < 1000 / options.fps) return;
                                    lastFrame = now;
                                    float[] frame = bands(data, rate, options);
                                    boolean signal = false;
                                    for (float value : frame) signal |= value > 0;
                                    if (signal) goodFrames++;
                                    if (goodFrames >= 3) {
                                        latest.set(new Frame(token, frame));
                                        if (posted.compareAndSet(false, true)) main.post(deliver);
                                    }
                                }
                            },
                            captureRate(options),
                            false,
                            true));
            check(candidate.setEnabled(true));
            if (token != generation || closed || !requested) {
                dispose(candidate);
                return;
            }
            visualizer = candidate;
            audio.postDelayed(
                    () -> {
                        if (token == generation && requested && goodFrames < 3) {
                            release();
                            if (session != 0) open(token, options, 0);
                            else fail(token, "No measurable FFT after 6 seconds");
                        }
                    },
                    6000);
        } catch (RuntimeException | LinkageError e) {
            dispose(candidate);
            if (session != 0 && token == generation && !closed && requested)
                open(token, options, 0);
            else fail(token, e.getClass().getSimpleName());
        }
    }

    private float[] bands(byte[] data, int rate, Options options) {
        if (data == null) return new float[options.bars];
        if (edges == null
                || edgesLength != data.length
                || edgesRate != rate
                || edgesCount != options.bars) {
            edges = FftBands.edges(data.length, rate, options.bars);
            edgesLength = data.length;
            edgesRate = rate;
            edgesCount = options.bars;
        }
        return edges == null
                ? new float[options.bars]
                : FftBands.compute(data, edges, options.gain);
    }

    /** Haptics need at least 30 frames per second to catch short kicks. */
    private static int captureRate(Options options) {
        int perSecond =
                options.haptics == HapticsMode.OFF ? options.fps : Math.max(options.fps, 30);
        return Math.min(Visualizer.getMaxCaptureRate(), perSecond * 1000);
    }

    // Runs inside SystemUI, which holds VIBRATE; the settings app itself never vibrates.
    @SuppressLint("MissingPermission")
    private void vibrate() {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        try {
            vibrator.vibrate(tick, media);
        } catch (RuntimeException e) {
            // The vibrator service can refuse a request; a missed tick is harmless.
        }
    }

    private static void check(int status) {
        if (status != Visualizer.SUCCESS)
            throw new IllegalStateException("Visualizer status=" + status);
    }

    private void fail(long token, String reason) {
        ModuleLog.w("FFT unavailable: " + reason);
        main.post(() -> {
            if (token == generation) {
                requested = false;
                retry.fail(SystemClock.uptimeMillis());
                latest.set(null);
            }
        });
    }

    public void stop() {
        requested = false;
        generation++;
        latest.set(null);
        main.removeCallbacks(deliver);
        posted.set(false);
        if (!closed) audio.post(this::release);
    }

    private void release() {
        Visualizer old = visualizer;
        visualizer = null;
        dispose(old);
    }

    private static void dispose(Visualizer old) {
        if (old == null) return;
        try {
            old.setEnabled(false);
        } catch (RuntimeException ignored) {
        }
        try {
            old.setDataCaptureListener(null, 0, false, false);
        } catch (RuntimeException ignored) {
        }
        try {
            old.release();
        } catch (RuntimeException ignored) {
        }
    }

    public void close() {
        if (closed) return;
        stop();
        closed = true;
        main.removeCallbacks(retarget);
        if (watching && manager != null)
            try {
                manager.unregisterAudioPlaybackCallback(playbackCallback);
            } catch (RuntimeException ignored) {
            }
        audio.removeCallbacksAndMessages(null);
        audio.post(() -> {
            release();
            thread.quitSafely();
        });
    }
}
