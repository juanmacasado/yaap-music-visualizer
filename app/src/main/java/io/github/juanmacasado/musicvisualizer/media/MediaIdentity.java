// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.media;

import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import java.util.Objects;

/**
 * Compares media snapshots by content. Metadata and icons arrive through Binder, so the same song
 * yields a new object on every read; some players, such as YouTube, publish a playback state every
 * second. Comparing objects by identity would reload the artwork each time.
 */
public final class MediaIdentity {
    private static final String[] ART_KEYS = {
        MediaMetadata.METADATA_KEY_ALBUM_ART,
        MediaMetadata.METADATA_KEY_ART,
        MediaMetadata.METADATA_KEY_DISPLAY_ICON
    };

    private MediaIdentity() {}

    /**
     * Same text, numbers and artwork URIs ({@link MediaMetadata#equals} ignores bitmaps), and the
     * same embedded bitmaps by presence and size, so artwork that arrives later still counts as a
     * change.
     */
    public static boolean sameTrack(MediaMetadata a, MediaMetadata b) {
        if (a == b) return true;
        if (a == null || b == null || !a.equals(b)) return false;
        for (String key : ART_KEYS) {
            if (!sameShape(a.getBitmap(key), b.getBitmap(key))) return false;
        }
        return true;
    }

    /** URI and resource icons compare by value; bitmap icons only by identity. */
    public static boolean sameIcon(Icon a, Icon b) {
        if (a == b) return true;
        if (a == null || b == null || a.getType() != b.getType()) return false;
        return switch (a.getType()) {
            case Icon.TYPE_URI, Icon.TYPE_URI_ADAPTIVE_BITMAP ->
                    Objects.equals(a.getUri(), b.getUri());
            case Icon.TYPE_RESOURCE ->
                    a.getResId() == b.getResId()
                            && Objects.equals(a.getResPackage(), b.getResPackage());
            default -> false;
        };
    }

    private static boolean sameShape(Bitmap a, Bitmap b) {
        if (a == null || b == null) return a == b;
        return a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight();
    }
}
