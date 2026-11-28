// SPDX-License-Identifier: GPL-3.0-only
package dev.yaap.musicenhancer.config;

import android.app.admin.DevicePolicyManager;
import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.provider.Settings;
import dev.yaap.musicenhancer.core.LockscreenPrivacy;

/** Reads the lock screen privacy settings of the current user. Runs off the main thread. */
final class PrivacySettings {
    // Settings.Secure keys that SystemUI uses for lock screen notifications and media.
    private static final String SHOW_NOTIFICATIONS = "lock_screen_show_notifications";
    private static final String SHOW_SENSITIVE_CONTENT = "lock_screen_allow_private_notifications";
    private static final String SHOW_MEDIA_CONTROLS = "media_controls_lock_screen";

    static final Uri[] URIS = {
            Settings.Secure.getUriFor(SHOW_NOTIFICATIONS),
            Settings.Secure.getUriFor(SHOW_SENSITIVE_CONTENT),
            Settings.Secure.getUriFor(SHOW_MEDIA_CONTROLS),
    };

    private PrivacySettings() {}

    static LockscreenPrivacy read(Context context) {
        try {
            ContentResolver resolver = context.getContentResolver();
            DevicePolicyManager policy = context.getSystemService(DevicePolicyManager.class);
            int disabled = policy == null ? 0 : policy.getKeyguardDisabledFeatures(null);
            // A missing sensitive-content value counts as hidden, matching SystemUI.
            return new LockscreenPrivacy(
                    Settings.Secure.getInt(resolver, SHOW_NOTIFICATIONS, 1) != 0,
                    Settings.Secure.getInt(resolver, SHOW_SENSITIVE_CONTENT, 0) != 0,
                    Settings.Secure.getInt(resolver, SHOW_MEDIA_CONTROLS, 1) != 0,
                    (disabled & DevicePolicyManager.KEYGUARD_DISABLE_SECURE_NOTIFICATIONS) != 0,
                    (disabled & DevicePolicyManager.KEYGUARD_DISABLE_UNREDACTED_NOTIFICATIONS) != 0);
        } catch (RuntimeException e) {
            return LockscreenPrivacy.HIDDEN;
        }
    }
}
