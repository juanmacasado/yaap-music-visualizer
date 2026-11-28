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
            Object key = Reflect.get(manager, "mMediaNotificationKey");
            if (!(key instanceof String)) return null;
            MediaSession.Token token = controller.getSessionToken();
            Object collection = Reflect.get(manager, "mNotifCollection");
            Object entry = fromMap(Reflect.get(collection, "mNotificationSet"), key);
            if (entry == null
                    || !(Reflect.get(entry, "mSbn") instanceof StatusBarNotification status))
                return null;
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
            Object pipeline = Reflect.get(manager, "mMediaDataManager");
            Object data = fromMap(Reflect.get(pipeline, "mediaEntries"), key);
            if (data == null
                    || Reflect.integer(data, "userId") != 0
                    || !player.equals(Reflect.get(data, "packageName"))
                    || !token.equals(Reflect.get(data, "token"))
                    || !sameTitle(title, Reflect.get(data, "song"))) return null;
            Object icon = Reflect.get(data, "artwork");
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
