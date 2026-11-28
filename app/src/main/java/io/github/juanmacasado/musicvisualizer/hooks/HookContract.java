// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/** The few window-state additions introduced in later YAAP source branches. */
final class HookContract {
    private HookContract() {}

    static String[] windowGuards(Class<?> state, int sdk) throws ReflectiveOperationException {
        requireField(state, "keyguardShowing", boolean.class);
        requireField(state, "statusBarState", int.class);
        List<String> guards = new ArrayList<>();
        for (String name : VisualizerRuntime.BLOCKERS) {
            try {
                requireField(state, name, boolean.class);
                guards.add(name);
            } catch (NoSuchFieldException missing) {
                if (sdk >= introducedIn(name)) throw missing;
            }
        }
        return guards.toArray(new String[0]);
    }

    private static int introducedIn(String name) {
        return switch (name) {
            case "isOnOrGoingToDream" -> 36;
            case "isAnimatingGoneToAod",
                    "isAnimatingSurfaceBehind",
                    "launchingActivityFromWidget" ->
                    37;
            default -> 35;
        };
    }

    static Field requireField(Class<?> owner, String name, Class<?> type)
            throws ReflectiveOperationException {
        Field field = Reflect.field(owner, name);
        if (Modifier.isStatic(field.getModifiers()) || !type.isAssignableFrom(field.getType())) {
            throw new ReflectiveOperationException(
                    "Unexpected field type: " + owner.getSimpleName() + "." + name);
        }
        return field;
    }
}
