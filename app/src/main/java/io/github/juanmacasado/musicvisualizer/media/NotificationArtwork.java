// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.media;

import android.app.Notification;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.os.Process;
import android.service.notification.StatusBarNotification;
import io.github.juanmacasado.musicvisualizer.hooks.Reflect;
import io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract;
import java.util.Map;

/** Reads the image already associated with the current media notification by SystemUI. */
public final class NotificationArtwork {
    private NotificationArtwork() {}

    public static Icon find(
            Object manager, MediaController controller, String player, MediaMetadata metadata) {
        if (manager == null || controller == null || metadata == null) return null;
        CharSequence title = metadata.getText(MediaMetadata.METADATA_KEY_TITLE);
        if (title == null || title.length() == 0)
            title = metadata.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        if (title == null || title.length() == 0) return null;
        try {
            Object key = Reflect.get(manager, SystemUiContract.MEDIA_NOTIFICATION_KEY);
            if (!(key instanceof String)) return null;
            MediaSession.Token token = controller.getSessionToken();
            Object collection = Reflect.get(manager, SystemUiContract.NOTIF_COLLECTION);
            Object entry = fromMap(Reflect.get(collection, SystemUiContract.NOTIFICATION_SET), key);
            if (entry == null
                    || !(Reflect.get(entry, SystemUiContract.NOTIFICATION_SBN)
                            instanceof StatusBarNotification status)) return null;
            if (!Process.myUserHandle().equals(status.getUser())
                    || !player.equals(status.getPackageName())) return null;
            Notification notification = status.getNotification();
            if (notification.visibility == Notification.VISIBILITY_SECRET
                    || notification.extras == null) return null;
            if (!token.equals(
                    notification.extras.getParcelable(
                            Notification.EXTRA_MEDIA_SESSION, MediaSession.Token.class)))
                return null;

            // YAAP has already resolved and sized optional artwork for its own media card.
            Icon mediaArtwork = fromMediaData(manager, key, token, player, title);
            if (mediaArtwork != null) return mediaArtwork;
            return sameTitle(title, notification.extras.getCharSequence(Notification.EXTRA_TITLE))
                    ? notification.getLargeIcon()
                    : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Icon fromMediaData(
            Object manager,
            Object key,
            MediaSession.Token token,
            String player,
            CharSequence title) {
        try {
            Object pipeline = Reflect.get(manager, SystemUiContract.MEDIA_DATA_MANAGER);
            Object data = fromMap(Reflect.get(pipeline, SystemUiContract.MEDIA_ENTRIES), key);
            if (data == null
                    || Reflect.integer(data, SystemUiContract.MEDIA_DATA_USER) != 0
                    || !player.equals(Reflect.get(data, SystemUiContract.MEDIA_DATA_PACKAGE))
                    || !token.equals(Reflect.get(data, SystemUiContract.MEDIA_DATA_TOKEN))
                    || !sameTitle(title, Reflect.get(data, SystemUiContract.MEDIA_DATA_SONG)))
                return null;
            Object icon = Reflect.get(data, SystemUiContract.MEDIA_DATA_ARTWORK);
            return icon instanceof Icon ? (Icon) icon : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Object fromMap(Object entries, Object key) {
        return entries instanceof Map<?, ?> map ? map.get(key) : null;
    }

    private static boolean sameTitle(CharSequence title, Object candidate) {
        return candidate instanceof CharSequence text && title.toString().contentEquals(text);
    }
}
