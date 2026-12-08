// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.media;

import android.app.WallpaperColors;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.net.Uri;
import android.os.Handler;
import io.github.juanmacasado.musicvisualizer.core.AlbumAccent;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.core.Options;
import io.github.juanmacasado.musicvisualizer.log.ModuleLog;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Bounded decode off main; generations reject obsolete track results. Never recycles player-owned
 * bitmaps.
 *
 * <p>SystemUI can open content URIs that the player cannot. A URI is followed only when the player
 * itself may read it, so a player cannot use SystemUI to put another app's images on the lock
 * screen.
 */
public final class ArtworkLoader {
    public interface Listener {
        void onArtwork(Bitmap bitmap, int color);
    }

    private static final int LIMIT = 8 * 1024 * 1024, EDGE = 1024;
    private final Context context;
    private final Handler main;
    private final Listener listener;
    private final ThreadPoolExecutor worker =
            new ThreadPoolExecutor(
                    1,
                    1,
                    10,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(1),
                    r -> {
                        Thread t = new Thread(r, Constants.threadName("art"));
                        t.setDaemon(true);
                        return t;
                    },
                    new ThreadPoolExecutor.DiscardOldestPolicy());
    private volatile long generation;
    private volatile boolean closed;

    public ArtworkLoader(Context context, Handler main, Listener listener) {
        this.context = context;
        this.main = main;
        this.listener = listener;
        worker.allowCoreThreadTimeOut(true);
    }

    public void clear() {
        generation++;
        worker.getQueue().clear();
    }

    public void load(MediaMetadata metadata, Icon notificationArt, String player) {
        if (closed) return;
        long token = ++generation;
        worker.getQueue().clear();
        if (metadata == null) {
            listener.onArtwork(null, Options.DEFAULT_COLOR);
            return;
        }
        worker.execute(() -> {
            if (token != generation) return;
            Bitmap bitmap = null;
            int color = Options.DEFAULT_COLOR;
            try {
                int playerUid = uidOf(player);
                for (String key :
                        new String[] {
                            MediaMetadata.METADATA_KEY_ALBUM_ART,
                            MediaMetadata.METADATA_KEY_ART,
                            MediaMetadata.METADATA_KEY_DISPLAY_ICON
                        })
                    try {
                        Bitmap source = metadata.getBitmap(key);
                        if (source != null && !source.isRecycled()) {
                            bitmap = ownedCopy(source);
                            break;
                        }
                    } catch (RuntimeException ignored) {
                    }
                if (bitmap == null)
                    for (String key :
                            new String[] {
                                MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
                                MediaMetadata.METADATA_KEY_ART_URI,
                                MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI
                            })
                        try {
                            String value = metadata.getString(key);
                            if (value == null) continue;
                            Uri uri = Uri.parse(value);
                            if (!playerCanRead(uri, playerUid)) continue;
                            bitmap = decode(uri);
                            if (bitmap != null) break;
                        } catch (Exception ignored) {
                        }
                if (bitmap == null && notificationArt != null) {
                    bitmap = decodeIcon(notificationArt, playerUid);
                    if (bitmap != null) ModuleLog.i("Artwork source: SystemUI media notification");
                }
                if (bitmap != null) color = albumColor(bitmap);
            } catch (Exception | OutOfMemoryError e) {
                bitmap = null;
            }
            Bitmap ready = bitmap;
            int tint = color;
            main.post(() -> {
                if (!closed && token == generation) listener.onArtwork(ready, tint);
            });
        });
    }

    private Bitmap decodeIcon(Icon icon, int playerUid) throws Exception {
        int type = icon.getType();
        if (type == Icon.TYPE_BITMAP
                && icon.loadDrawable(context) instanceof BitmapDrawable drawable) {
            return ownedCopy(drawable.getBitmap());
        }
        if (type == Icon.TYPE_URI || type == Icon.TYPE_URI_ADAPTIVE_BITMAP) {
            Uri uri = icon.getUri();
            if (uri != null && playerCanRead(uri, playerUid)) return decode(uri);
        }
        return null;
    }

    private int uidOf(String player) {
        if (player == null || player.isEmpty()) return -1;
        try {
            return context.getPackageManager().getPackageUid(player, 0);
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return -1;
        }
    }

    private boolean playerCanRead(Uri uri, int playerUid) {
        if (playerUid < 0 || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) return false;
        try {
            // Covers both URI grants and the provider's own permissions. Any failure counts as
            // denied.
            return context.checkContentUriPermissionFull(
                            uri, -1, playerUid, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    == PackageManager.PERMISSION_GRANTED;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private Bitmap ownedCopy(Bitmap source) {
        double scale =
                Math.min(1.0, EDGE / (double) Math.max(source.getWidth(), source.getHeight()));
        Bitmap small =
                Bitmap.createScaledBitmap(
                        source,
                        Math.max(1, (int) (source.getWidth() * scale)),
                        Math.max(1, (int) (source.getHeight() * scale)),
                        true);
        // Always make an owned software copy, including when createScaledBitmap returns source.
        Bitmap copy = small.copy(Bitmap.Config.ARGB_8888, false);
        if (small != source) small.recycle();
        return copy;
    }

    private Bitmap decode(Uri uri) throws Exception {
        byte[] bytes;
        try (InputStream in = context.getContentResolver().openInputStream(uri);
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int read, total = 0;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > LIMIT) return null;
                out.write(buffer, 0, read);
            }
            bytes = out.toByteArray();
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0
                || bounds.outHeight <= 0
                || bounds.outWidth > 32768
                || bounds.outHeight > 32768) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        opts.inSampleSize = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / opts.inSampleSize > EDGE)
            opts.inSampleSize *= 2;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
    }

    /**
     * The color of SystemUI's media player for this artwork: the Material You accent from {@link
     * AlbumAccent}. {@link WallpaperColors#fromBitmap} scales the image down itself; this runs on
     * the worker thread.
     */
    static int albumColor(Bitmap bitmap) {
        try {
            return AlbumAccent.fromPopulation(population(WallpaperColors.fromBitmap(bitmap)));
        } catch (RuntimeException e) {
            return Options.DEFAULT_COLOR;
        }
    }

    /**
     * {@code getAllColors()} is hidden from apps but available inside SystemUI. Without it, the
     * three public main colors are used without counts, as AOSP does for such colors.
     */
    @SuppressWarnings("unchecked")
    private static java.util.Map<Integer, Integer> population(WallpaperColors colors) {
        try {
            Object all = WallpaperColors.class.getMethod("getAllColors").invoke(colors);
            if (all instanceof java.util.Map<?, ?> map && !map.isEmpty())
                return (java.util.Map<Integer, Integer>) map;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Fall through to the public colors.
        }
        java.util.Map<Integer, Integer> main = new java.util.LinkedHashMap<>();
        for (android.graphics.Color c :
                new android.graphics.Color[] {
                    colors.getPrimaryColor(), colors.getSecondaryColor(), colors.getTertiaryColor()
                }) if (c != null) main.put(c.toArgb(), 0);
        return main;
    }

    public void close() {
        closed = true;
        clear();
        worker.shutdownNow();
    }
}
