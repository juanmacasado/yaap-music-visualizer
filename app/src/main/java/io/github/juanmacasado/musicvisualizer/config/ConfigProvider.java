// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.config;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import java.util.Map;

/** Only the module and SystemUI UID may read. No external write methods exist. */
public final class ConfigProvider extends ContentProvider {
    public static final String AUTHORITY = "io.github.juanmacasado.musicvisualizer.config";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY + "/config");
    public static final String PREFS = "settings";

    /** The only method callers may use; it returns all settings as a Bundle. */
    public static final String METHOD_SNAPSHOT = "snapshot";

    @Override
    public boolean onCreate() {
        return true;
    }

    private void enforceReader() {
        int uid = Binder.getCallingUid();
        if (uid == Process.myUid()) return;
        try {
            int sysui =
                    getContext().getPackageManager().getPackageUid(Constants.SYSTEMUI_PACKAGE, 0);
            if (uid == sysui) return;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        throw new SecurityException("SystemUI UID required");
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        enforceReader();
        if (!METHOD_SNAPSHOT.equals(method) || arg != null)
            throw new IllegalArgumentException("read-only snapshot");
        Bundle result = new Bundle();
        for (Map.Entry<String, ?> e :
                getContext().getSharedPreferences(PREFS, 0).getAll().entrySet()) {
            Object v = e.getValue();
            if (v instanceof Boolean) result.putBoolean(e.getKey(), (Boolean) v);
            if (v instanceof Integer) result.putInt(e.getKey(), (Integer) v);
        }
        return result;
    }

    @Override
    public Cursor query(Uri u, String[] p, String s, String[] a, String sort) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String getType(Uri u) {
        enforceReader();
        return "vnd.android.cursor.item/vnd.yaap.config";
    }

    @Override
    public Uri insert(Uri u, ContentValues v) {
        throw new SecurityException("read-only");
    }

    @Override
    public int update(Uri u, ContentValues v, String s, String[] a) {
        throw new SecurityException("read-only");
    }

    @Override
    public int delete(Uri u, String s, String[] a) {
        throw new SecurityException("read-only");
    }
}
