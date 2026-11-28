// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.media;

import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Handler;

/** Follows SystemUI's selected local session, without controlling playback. Main thread only. */
public final class MediaTracker {
    public interface Listener {
        void onMedia(MediaMetadata metadata, boolean playing, String packageName);
    }

    private final Handler main;
    private final Listener listener;
    private MediaController controller;
    private MediaController.Callback callback;
    private long epoch;

    public MediaTracker(Handler main, Listener listener) {
        this.main = main;
        this.listener = listener;
    }

    public void bind(MediaController next, MediaMetadata metadata) {
        if (controller == null
                || next == null
                || !controller.getSessionToken().equals(next.getSessionToken())) {
            close();
            controller = next;
            if (next != null) {
                final long token = ++epoch;
                callback =
                        new MediaController.Callback() {
                            @Override
                            public void onMetadataChanged(MediaMetadata m) {
                                if (token == epoch) publish(m);
                            }

                            @Override
                            public void onPlaybackStateChanged(PlaybackState s) {
                                if (token == epoch) publishCurrent();
                            }

                            @Override
                            public void onSessionDestroyed() {
                                if (token == epoch) close();
                            }
                        };
                try {
                    next.registerCallback(callback, main);
                } catch (RuntimeException e) {
                    close();
                    return;
                }
            }
        }
        if (metadata == null && controller != null) publishCurrent();
        else publish(metadata);
    }

    private void publishCurrent() {
        try {
            publish(controller == null ? null : controller.getMetadata());
        } catch (RuntimeException e) {
            close();
        }
    }

    private void publish(MediaMetadata metadata) {
        if (controller == null) {
            listener.onMedia(null, false, "");
            return;
        }
        try {
            PlaybackState state = controller.getPlaybackState();
            MediaController.PlaybackInfo route = controller.getPlaybackInfo();
            boolean local =
                    route != null
                            && route.getPlaybackType()
                                    == MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL;
            listener.onMedia(
                    metadata,
                    local && state != null && state.getState() == PlaybackState.STATE_PLAYING,
                    controller.getPackageName());
        } catch (RuntimeException e) {
            close();
        }
    }

    public void close() {
        epoch++;
        if (controller != null && callback != null)
            try {
                controller.unregisterCallback(callback);
            } catch (RuntimeException ignored) {
            }
        controller = null;
        callback = null;
        listener.onMedia(null, false, "");
    }
}
