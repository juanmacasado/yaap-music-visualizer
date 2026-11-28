// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** Names shared by the settings app and the code that runs inside SystemUI. */
public final class Constants {
    public static final String SYSTEMUI_PACKAGE = "com.android.systemui";

    private Constants() {}

    /** Names a worker thread so it can be told apart from SystemUI's own threads. */
    public static String threadName(String role) {
        return "YAAPMV-" + role;
    }
}
