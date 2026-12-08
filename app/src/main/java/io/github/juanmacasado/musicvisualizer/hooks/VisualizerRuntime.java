// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import static io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.*;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.Icon;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import io.github.juanmacasado.musicvisualizer.audio.PulseCapture;
import io.github.juanmacasado.musicvisualizer.config.ConfigClient;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.core.HapticsMode;
import io.github.juanmacasado.musicvisualizer.core.LockscreenGate;
import io.github.juanmacasado.musicvisualizer.core.LockscreenPrivacy;
import io.github.juanmacasado.musicvisualizer.core.Options;
import io.github.juanmacasado.musicvisualizer.core.PulseColorMode;
import io.github.juanmacasado.musicvisualizer.core.VisibilityPolicy;
import io.github.juanmacasado.musicvisualizer.log.ModuleLog;
import io.github.juanmacasado.musicvisualizer.media.ArtworkLoader;
import io.github.juanmacasado.musicvisualizer.media.MediaIdentity;
import io.github.juanmacasado.musicvisualizer.media.MediaTracker;
import io.github.juanmacasado.musicvisualizer.media.NotificationArtwork;
import io.github.juanmacasado.musicvisualizer.ui.SafeOverlay;
import java.util.Collections;
import java.util.List;

/** Owned resources belong to one attached WindowRootView. All view mutations run on main. */
public final class VisualizerRuntime {
    private static final String POWERAMP_PACKAGE = "com.maxmpz.audioplayer";
    private static final String USER_SWITCHED = "android.intent.action.USER_SWITCHED";
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable render = this::render;
    private final ViewGroup root;
    private final String[] windowGuards;
    private final Context context;
    private final Runnable failure;
    private final MediaTracker media;
    private final ArtworkLoader artwork;
    private final ConfigClient config;
    private final View.OnLayoutChangeListener layoutListener;
    private final BroadcastReceiver receiver;
    private SafeOverlay overlay;
    private View behind, front, bouncer, keyguard;
    private Object windowState, scrimController, udfpsController;
    private Object mediaManager;
    private Options options = new Options(Collections.emptyMap());
    private LockscreenPrivacy privacy = LockscreenPrivacy.HIDDEN;
    private MediaController selectedController;
    private MediaMetadata selectedMetadata, metadata, requestedArt;
    private Icon requestedNotificationArt;
    private Bitmap bitmap;
    private int albumColor = Options.DEFAULT_COLOR;
    private boolean playing, closed, receiverRegistered, primaryUser, forcedFinger;
    private boolean userSwitched,
            screenOff,
            renderQueued,
            mediaDirty,
            mediaBound,
            firstSnapshot = true;
    private boolean artworkPending;
    private String lastRenderReason;
    private String player = "";
    private PulseCapture capture;
    private final AudioManager audioManager;
    private final AudioManager.AudioPlaybackCallback playbackWatcher;
    private final Runnable recheckPlayback = this::queueRender;
    private boolean playbackWatched, backgroundHaptics;

    public VisualizerRuntime(ViewGroup root, String[] windowGuards, Runnable failure) {
        this.root = root;
        this.context = root.getContext();
        this.failure = failure;
        this.windowGuards = windowGuards;
        artwork =
                new ArtworkLoader(
                        context,
                        main,
                        (art, color) ->
                                guarded(() -> {
                                    if (closed) return;
                                    bitmap = art;
                                    albumColor = color;
                                    artworkPending = false;
                                    if (overlay != null) {
                                        overlay.art.setBitmap(showArtwork() ? art : null);
                                        overlay.pulse.configure(options, pulseTint());
                                    }
                                    queueRender();
                                }));
        media =
                new MediaTracker(
                        main,
                        (data, active, pkg) -> {
                            if (closed) return;
                            if (!MediaIdentity.sameTrack(data, metadata) || !pkg.equals(player))
                                clearArtwork();
                            metadata = data;
                            playing = active;
                            player = pkg;
                            if (!active) hideNow();
                            queueRender();
                        });
        layoutListener =
                (v, l, t, r, b, ol, ot, or, ob) -> {
                    if (r - l != or - ol || b - t != ob - ot) hideNow();
                    surfaceChanged();
                };
        root.addOnLayoutChangeListener(layoutListener);
        receiver =
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context c, Intent intent) {
                        String action = intent.getAction();
                        if (USER_SWITCHED.equals(action)) userSwitched = true;
                        if (Intent.ACTION_SCREEN_OFF.equals(action)) screenOff = true;
                        if (Intent.ACTION_SCREEN_ON.equals(action)) screenOff = false;
                        // Screen on also refreshes lock screen privacy, including device admin
                        // policy.
                        if (Intent.ACTION_USER_UNLOCKED.equals(action)
                                || Intent.ACTION_SCREEN_ON.equals(action)) config.request();
                        surfaceChanged();
                    }
                };
        audioManager = context.getSystemService(AudioManager.class);
        // Music starting or stopping outside the lock screen matters for background haptics.
        playbackWatcher =
                new AudioManager.AudioPlaybackCallback() {
                    @Override
                    public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
                        if (options.pulse && options.haptics == HapticsMode.WHILE_PLAYING) {
                            queueRender();
                            // isMusicActive() can lag the callback; look again a moment later.
                            main.removeCallbacks(recheckPlayback);
                            main.postDelayed(recheckPlayback, 1000);
                        }
                    }
                };
        if (audioManager != null)
            try {
                audioManager.registerAudioPlaybackCallback(playbackWatcher, main);
                playbackWatched = true;
            } catch (RuntimeException e) {
                ModuleLog.w("Playback observer unavailable; background haptics disabled");
            }
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(USER_SWITCHED);
        filter.addAction(Intent.ACTION_USER_UNLOCKED);
        try {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            receiverRegistered = true;
        } catch (RuntimeException e) {
            closed = true;
            root.removeOnLayoutChangeListener(layoutListener);
            artwork.close();
            throw e;
        }
        config =
                new ConfigClient(
                        context,
                        main,
                        (value, primary, lockscreen) ->
                                guarded(() -> {
                                    boolean changed =
                                            firstSnapshot
                                                    || options.art != value.art
                                                    || options.pulse != value.pulse
                                                    || primaryUser != primary
                                                    || !privacy.equals(lockscreen);
                                    options = value;
                                    primaryUser = primary;
                                    privacy = lockscreen;
                                    if (changed) {
                                        firstSnapshot = false;
                                        ModuleLog.i(
                                                "Config applied; art="
                                                        + value.art
                                                        + " pulse="
                                                        + value.pulse
                                                        + " primaryUser="
                                                        + primary
                                                        + " lockscreenMedia="
                                                        + lockscreen.mayShowMedia()
                                                        + " lockscreenArtwork="
                                                        + lockscreen.mayShowArtwork());
                                    }
                                    if (overlay != null) {
                                        overlay.art.configure(value);
                                        overlay.pulse.configure(value, pulseTint());
                                    }
                                    surfaceChanged();
                                }));
    }

    private void guarded(Runnable action) {
        if (closed) return;
        try {
            action.run();
        } catch (Throwable error) {
            ModuleLog.e("Async callback failed", error);
            failure.run();
        }
    }

    public boolean isClosed() {
        return closed;
    }

    public void state(Object value) {
        windowState = value;
        surfaceChanged();
    }

    public void scrim(Object value) {
        scrimController = value;
        surfaceChanged();
    }

    public void udfps(Object value, boolean finger) {
        udfpsController = value;
        forcedFinger = finger;
        hideNow();
        surfaceChanged();
    }

    public void mediaSource(Object manager) {
        if (closed) return;
        mediaManager = manager;
        mediaDirty = true;
        if (mayPrepare()) queueRender();
    }

    private void refreshMediaSource() throws ReflectiveOperationException {
        if (mediaManager == null) return;
        // YAAP can update these fields on its executor after dispatchUpdateMediaMetaData.
        // Read them directly once the lockscreen is eligible instead of using an old snapshot.
        MediaController current = (MediaController) Reflect.get(mediaManager, MEDIA_CONTROLLER);
        MediaMetadata metadata = (MediaMetadata) Reflect.get(mediaManager, MEDIA_METADATA);
        if (selectedController == current && MediaIdentity.sameTrack(selectedMetadata, metadata))
            return;
        hideNow();
        selectedController = current;
        selectedMetadata = metadata;
        mediaDirty = true;
    }

    private boolean mayPrepare() {
        return VisibilityPolicy.mayPrepare(options, primaryUser, userSwitched);
    }

    private boolean showArtwork() {
        return options.art && privacy.mayShowArtwork();
    }

    private int pulseTint() {
        return options.colorMode == PulseColorMode.ALBUM && privacy.mayShowArtwork()
                ? albumColor
                : options.color;
    }

    private void surfaceChanged() {
        if (closed || (!mayPrepare() && overlay == null && !mediaBound)) return;
        try {
            // Inside a SystemUI hook, only hide the existing layer. Creation, audio and
            // media-controller operations run after the current SystemUI callback returns.
            if (overlay != null
                    && overlay.getVisibility() == View.VISIBLE
                    && surfaceBlock() != null) hideNow();
            queueRender();
        } catch (Throwable error) {
            ModuleLog.e("Failed to check the lockscreen state", error);
            failure.run();
        }
    }

    private void queueRender() {
        if (closed || renderQueued) return;
        renderQueued = true;
        main.post(render);
    }

    public void hideNow() {
        if (overlay != null) overlay.setVisibility(View.INVISIBLE);
    }

    // A null reason denotes success. Render logs the first blocker without recording media data.
    private String surfaceBlock() throws ReflectiveOperationException {
        SystemUiSignals.Tracked tracked =
                new SystemUiSignals.Tracked(
                        mayPrepare(),
                        privacy.mayShowMedia(),
                        screenOff,
                        forcedFinger,
                        userSwitched);
        return LockscreenGate.blockReason(
                new SystemUiSignals(
                        tracked,
                        root,
                        bouncer,
                        windowState,
                        windowGuards,
                        scrimController,
                        udfpsController,
                        () -> userSwitched = true));
    }

    private void reportRender(String reason) {
        if (reason.equals(lastRenderReason)) return;
        lastRenderReason = reason;
        ModuleLog.i("Render: " + reason);
    }

    // SystemUI view IDs are not known at compile time, so they are looked up by name.
    @SuppressLint("DiscouragedApi")
    private int id(String name) {
        return context.getResources().getIdentifier(name, "id", Constants.SYSTEMUI_PACKAGE);
    }

    private boolean mount() {
        if (overlay != null)
            return overlay.getParent() != null
                    && root.findViewById(id(SCRIM_BEHIND_ID)) == behind
                    && behind.getParent() == overlay.getParent()
                    && front.getParent() == overlay.getParent();
        behind = root.findViewById(id(SCRIM_BEHIND_ID));
        front = root.findViewById(id(SCRIM_IN_FRONT_ID));
        bouncer = root.findViewById(id(BOUNCER_ID));
        keyguard = root.findViewById(id(KEYGUARD_ROOT_ID));
        if (behind == null
                || front == null
                || bouncer == null
                || keyguard == null
                || !(behind.getParent() instanceof FrameLayout)) return false;
        FrameLayout parent = (FrameLayout) behind.getParent();
        if (front.getParent() != parent
                || keyguard.getParent() != parent
                || bouncer.getParent() != parent) return false;
        int index = parent.indexOfChild(behind) + 1;
        if (index <= 0
                || parent.indexOfChild(keyguard) < index
                || parent.indexOfChild(front) < index) return false;
        overlay = new SafeOverlay(context);
        overlay.art.configure(options);
        overlay.pulse.configure(options, pulseTint());
        parent.addView(overlay, index, new FrameLayout.LayoutParams(-1, -1));
        return true;
    }

    private void render() {
        renderQueued = false;
        if (closed) return;
        try {
            if (!mayPrepare()) {
                if (options.art || options.pulse) reportRender("options or user disabled");
                else lastRenderReason = null;
                suspend();
                closeCapture();
                if (mediaBound) {
                    mediaBound = false;
                    media.close();
                }
                return;
            }
            String blocker = surfaceBlock();
            if (blocker != null) {
                reportRender(blocker);
                suspend();
                return;
            }
            refreshMediaSource();
            if (mediaDirty || !mediaBound) {
                mediaDirty = false;
                mediaBound = true;
                media.bind(selectedController, selectedMetadata);
            }
            boolean allowedPlayer =
                    playing && (!options.powerampOnly || POWERAMP_PACKAGE.equals(player));
            if (!allowedPlayer) {
                reportRender(
                        selectedController == null
                                ? "SystemUI has no selected media session"
                                : "media is not local/playing or filtered");
                suspend();
                return;
            }
            if (root.getDisplay() == null
                    || root.getDisplay().getRotation() != Surface.ROTATION_0) {
                reportRender("unknown display or non-zero rotation");
                suspend();
                return;
            }
            Object params = Reflect.get(udfpsController, OVERLAY_PARAMS_FIELD);
            Rect sensor = new Rect((Rect) Reflect.get(params, SENSOR_BOUNDS));
            int width = Reflect.integer(params, NATURAL_WIDTH);
            int height = Reflect.integer(params, NATURAL_HEIGHT);
            if (!VisibilityPolicy.validSensorBounds(
                    Reflect.integer(params, ROTATION),
                    width,
                    height,
                    root.getWidth(),
                    root.getHeight(),
                    sensor.left,
                    sensor.top,
                    sensor.right,
                    sensor.bottom)) {
                reportRender(
                        "UDFPS geometry mismatch: display="
                                + width
                                + "x"
                                + height
                                + " root="
                                + root.getWidth()
                                + "x"
                                + root.getHeight());
                suspend();
                return;
            }
            if (!mount()
                    || !overlay.isAttachedToWindow()
                    || bouncer.getVisibility() == View.VISIBLE) {
                reportRender("overlay hierarchy or bouncer rejected");
                suspend();
                return;
            }
            overlay.sensor(sensor);
            boolean showArt = showArtwork(), showPulse = options.pulse;
            boolean needArtwork =
                    showArt
                            || (showPulse
                                    && options.colorMode == PulseColorMode.ALBUM
                                    && privacy.mayShowArtwork());
            if (needArtwork && metadata != null) {
                Icon notificationArt =
                        NotificationArtwork.find(
                                mediaManager, selectedController, player, metadata);
                if (!MediaIdentity.sameTrack(requestedArt, metadata)
                        || !MediaIdentity.sameIcon(requestedNotificationArt, notificationArt)) {
                    requestedArt = metadata;
                    requestedNotificationArt = notificationArt;
                    artworkPending = true;
                    ModuleLog.i("Artwork requested");
                    artwork.load(metadata, notificationArt, player);
                }
            }
            if (!needArtwork) clearArtwork();
            overlay.art.setBitmap(showArt ? bitmap : null);
            overlay.pulse.setVisibility(showPulse ? View.VISIBLE : View.GONE);
            overlay.setVisibility(showArt || showPulse ? View.VISIBLE : View.GONE);
            if (showArt)
                reportRender(
                        bitmap != null
                                ? "artwork visible"
                                : artworkPending
                                        ? "artwork decoding"
                                        : metadata == null
                                                ? "media metadata absent"
                                                : "artwork missing or unreadable");
            else if (options.art) reportRender("artwork hidden by lock screen privacy settings");
            else if (showPulse) reportRender("Pulse layer allowed");
            if (showPulse) {
                reportBackgroundHaptics(false);
                capture().start(options, player);
            } else closeCapture();
        } catch (Throwable e) {
            ModuleLog.e("Safety check failed; disabled for this process", e);
            failure.run();
        }
    }

    // Keeps the capture object, and with it the retry delay after a failure, across lock screen
    // cycles.
    private void suspend() {
        hideNow();
        boolean haptics = wantsBackgroundHaptics();
        reportBackgroundHaptics(haptics);
        if (haptics) capture().start(options, player);
        else if (capture != null) capture.stop();
        if (requestedArt != null || bitmap != null) clearArtwork();
    }

    private PulseCapture capture() {
        if (capture == null)
            capture =
                    new PulseCapture(
                            context,
                            main,
                            bands -> {
                                if (!closed
                                        && overlay != null
                                        && overlay.getVisibility() == View.VISIBLE)
                                    overlay.pulse.data(bands);
                            });
        return capture;
    }

    /**
     * With {@link HapticsMode#WHILE_PLAYING}, bass beats keep vibrating while the effects are
     * hidden, as long as Pulse is enabled and music plays. Only the capture runs; nothing is drawn.
     */
    private boolean wantsBackgroundHaptics() {
        return options.pulse
                && options.haptics == HapticsMode.WHILE_PLAYING
                && mayPrepare()
                && audioManager != null
                && audioManager.isMusicActive();
    }

    private void reportBackgroundHaptics(boolean running) {
        if (running == backgroundHaptics) return;
        backgroundHaptics = running;
        ModuleLog.i(
                running ? "Background bass haptics started" : "Background bass haptics stopped");
    }

    private void closeCapture() {
        reportBackgroundHaptics(false);
        if (capture != null) {
            capture.close();
            capture = null;
        }
        if (overlay != null) overlay.pulse.clear();
    }

    private void clearArtwork() {
        if (requestedArt != null || bitmap != null) artwork.clear();
        requestedArt = null;
        requestedNotificationArt = null;
        bitmap = null;
        albumColor = Options.DEFAULT_COLOR;
        artworkPending = false;
        if (overlay != null) {
            overlay.art.clear();
            overlay.pulse.configure(options, pulseTint());
        }
    }

    public void close() {
        if (closed) return;
        closed = true;
        main.removeCallbacks(render);
        main.removeCallbacks(recheckPlayback);
        if (overlay != null) overlay.setVisibility(View.GONE);
        if (capture != null) {
            capture.close();
            capture = null;
        }
        if (playbackWatched)
            try {
                audioManager.unregisterAudioPlaybackCallback(playbackWatcher);
            } catch (RuntimeException ignored) {
            }
        media.close();
        artwork.close();
        config.close();
        root.removeOnLayoutChangeListener(layoutListener);
        if (receiverRegistered)
            try {
                context.unregisterReceiver(receiver);
            } catch (RuntimeException ignored) {
            }
        if (overlay != null) {
            overlay.art.clear();
            overlay.pulse.clear();
            ViewGroup parent = (ViewGroup) overlay.getParent();
            if (parent != null) parent.removeView(overlay);
        }
        overlay = null;
        metadata = null;
        bitmap = null;
        windowState = scrimController = udfpsController = mediaManager = null;
    }
}
