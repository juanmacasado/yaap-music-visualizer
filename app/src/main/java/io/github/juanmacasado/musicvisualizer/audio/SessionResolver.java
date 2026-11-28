// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import java.lang.reflect.Method;

/** Optional privileged path. Never selects another player's session as a fallback. */
public final class SessionResolver {
    private SessionResolver() {}

    public static int select(Context context, String player) {
        if (player == null || player.isEmpty()) return 0;
        try {
            int uid = context.getPackageManager().getPackageUid(player, 0);
            AudioManager audio = context.getSystemService(AudioManager.class);
            if (audio == null) return 0;
            Method clientUid = AudioPlaybackConfiguration.class.getDeclaredMethod("getClientUid");
            Method sessionId = AudioPlaybackConfiguration.class.getDeclaredMethod("getSessionId");
            Method active = AudioPlaybackConfiguration.class.getDeclaredMethod("isActive");
            clientUid.setAccessible(true);
            sessionId.setAccessible(true);
            active.setAccessible(true);
            for (AudioPlaybackConfiguration c : audio.getActivePlaybackConfigurations()) {
                if ((Integer) clientUid.invoke(c) != uid || !(Boolean) active.invoke(c)) continue;
                if (c.getAudioAttributes().getUsage() != AudioAttributes.USAGE_MEDIA) continue;
                int id = (Integer) sessionId.invoke(c);
                if (id > 0) return id;
            }
        } catch (android.content.pm.PackageManager.NameNotFoundException
                | ReflectiveOperationException
                | RuntimeException
                | LinkageError ignored) {
        }
        return 0;
    }
}
