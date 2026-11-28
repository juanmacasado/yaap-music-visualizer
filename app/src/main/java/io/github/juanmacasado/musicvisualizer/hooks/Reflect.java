// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import java.lang.reflect.Field;

public final class Reflect {
    private Reflect() {}

    public static Object get(Object target, String name) throws ReflectiveOperationException {
        return field(target.getClass(), name).get(target);
    }

    public static Field field(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    public static boolean bool(Object o, String n) throws ReflectiveOperationException {
        Object v = get(o, n);
        if (!(v instanceof Boolean)) throw new IllegalArgumentException(n);
        return (Boolean) v;
    }

    public static int integer(Object o, String n) throws ReflectiveOperationException {
        Object v = get(o, n);
        if (!(v instanceof Integer)) throw new IllegalArgumentException(n);
        return (Integer) v;
    }

    public static float decimal(Object o, String n) throws ReflectiveOperationException {
        Object v = get(o, n);
        if (!(v instanceof Float)) throw new IllegalArgumentException(n);
        return (Float) v;
    }
}
