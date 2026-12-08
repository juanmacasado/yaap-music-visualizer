// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.config;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.core.LockscreenPrivacy;
import io.github.juanmacasado.musicvisualizer.core.Options;
import io.github.juanmacasado.musicvisualizer.log.ModuleLog;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ConfigClient {
    public interface Listener {
        void onOptions(Options options, boolean primaryUser, LockscreenPrivacy privacy);
    }

    private final Context context;
    private final Handler main;
    private final Listener listener;
    private final ExecutorService worker =
            Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, Constants.threadName("config"));
                t.setDaemon(true);
                return t;
            });
    private final ContentObserver observer;
    private final Runnable reload;
    private boolean closed, registered;
    private long generation;

    public ConfigClient(Context context, Handler main, Listener listener) {
        this.context = context;
        this.main = main;
        this.listener = listener;
        reload = this::load;
        observer =
                new ContentObserver(main) {
                    @Override
                    public void onChange(boolean self) {
                        request();
                    }
                };
        worker.execute(() -> {
            try {
                context.getContentResolver()
                        .registerContentObserver(ConfigProvider.URI, false, observer);
                registered = true;
                for (Uri setting : PrivacySettings.URIS) {
                    context.getContentResolver().registerContentObserver(setting, false, observer);
                }
            } catch (RuntimeException e) {
                ModuleLog.w("Config observer unavailable");
            }
        });
        request();
    }

    public void request() {
        if (!closed) {
            generation++;
            main.removeCallbacks(reload);
            main.postDelayed(reload, 150);
        }
    }

    @SuppressWarnings(
            "deprecation") // Primitive-only Bundle values supplied by our read-only provider.
    private void load() {
        if (closed) return;
        long token = generation;
        worker.execute(() -> {
            Map<String, Object> map = new HashMap<>();
            try {
                Bundle bundle =
                        context.getContentResolver()
                                .call(
                                        ConfigProvider.URI,
                                        ConfigProvider.METHOD_SNAPSHOT,
                                        null,
                                        null);
                if (bundle != null)
                    for (String key : bundle.keySet()) map.put(key, bundle.get(key));
                else map = null;
            } catch (RuntimeException e) {
                map = null;
            }
            // Missing settings take their defaults; unreadable settings turn everything off.
            if (map == null) ModuleLog.w("Config unavailable; functions disabled");
            Options snapshot = map == null ? Options.DISABLED : new Options(map);
            boolean primary = currentUserIsPrimary();
            LockscreenPrivacy privacy = PrivacySettings.read(context);
            main.post(() -> {
                if (!closed && generation == token) listener.onOptions(snapshot, primary, privacy);
            });
        });
    }

    private static boolean currentUserIsPrimary() {
        try {
            Object user =
                    Class.forName("android.app.ActivityManager")
                            .getDeclaredMethod("getCurrentUser")
                            .invoke(null);
            return Integer.valueOf(0).equals(user);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    public void close() {
        if (closed) return;
        closed = true;
        generation++;
        main.removeCallbacks(reload);
        worker.execute(() -> {
            if (registered)
                try {
                    context.getContentResolver().unregisterContentObserver(observer);
                } catch (RuntimeException ignored) {
                }
        });
        worker.shutdown();
    }
}
