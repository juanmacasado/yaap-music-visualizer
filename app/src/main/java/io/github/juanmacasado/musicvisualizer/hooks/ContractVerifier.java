// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.FieldSpec;
import io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.MethodSpec;
import io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.TypeSpec;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks {@link SystemUiContract} against the running SystemUI. Any missing required class, field
 * or method, or an unexpected type, throws, and the module then installs no hooks at all.
 */
final class ContractVerifier {
    private static final String PREFIX = Constants.SYSTEMUI_PACKAGE + ".";

    /** The verified classes and methods, ready to hook. */
    record Verified(
            Map<String, Class<?>> types, Map<String, Method> methods, String[] windowGuards) {
        Class<?> type(String key) {
            return types.get(key);
        }

        /** Returns {@code null} for an optional method that is absent. */
        Method method(String owner, String name) {
            return methods.get(owner + "." + name);
        }
    }

    private ContractVerifier() {}

    static Verified verify(ClassLoader loader, int sdk) throws ReflectiveOperationException {
        Map<String, Class<?>> types = new HashMap<>();
        for (TypeSpec spec : SystemUiContract.TYPES) {
            Class<?> type = find(loader, spec.names());
            if (type == null && spec.required()) {
                throw new ClassNotFoundException(PREFIX + spec.names().get(0));
            }
            if (type != null) types.put(spec.key(), type);
        }
        for (FieldSpec spec : SystemUiContract.FIELDS) {
            if (spec.required()) checkField(spec, types, loader, sdk);
        }
        String[] guards = windowGuards(types.get(SystemUiContract.STATE), types, loader, sdk);

        Map<String, Method> methods = new HashMap<>();
        Map<String, Boolean> groups = new HashMap<>();
        for (MethodSpec spec : SystemUiContract.METHODS) {
            Method method = findMethod(spec, types, loader);
            if (spec.group() != null)
                groups.merge(spec.group(), method != null, Boolean::logicalOr);
            if (method == null) {
                if (spec.required() && spec.group() == null) {
                    throw new NoSuchMethodException(spec.owner() + "." + spec.name());
                }
                continue;
            }
            methods.put(spec.owner() + "." + spec.name(), method);
        }
        for (Map.Entry<String, Boolean> group : groups.entrySet()) {
            if (!group.getValue()) throw new NoSuchMethodException(group.getKey());
        }
        return new Verified(types, methods, guards);
    }

    /** The window guards present in {@code state}; a missing guard is an error from its SDK on. */
    static String[] windowGuards(Class<?> state, int sdk) throws ReflectiveOperationException {
        return windowGuards(state, Map.of(SystemUiContract.STATE, state), null, sdk);
    }

    private static String[] windowGuards(
            Class<?> state, Map<String, Class<?>> types, ClassLoader loader, int sdk)
            throws ReflectiveOperationException {
        List<String> present = new ArrayList<>();
        for (FieldSpec spec : SystemUiContract.WINDOW_GUARDS) {
            Field field = presentField(state, spec.name());
            if (field == null) {
                if (sdk >= spec.sinceSdk()) throw new NoSuchFieldException(spec.name());
                continue;
            }
            checkType(spec, field, types, loader);
            present.add(spec.name());
        }
        return present.toArray(new String[0]);
    }

    private static void checkField(
            FieldSpec spec, Map<String, Class<?>> types, ClassLoader loader, int sdk)
            throws ReflectiveOperationException {
        Field field = presentField(types.get(spec.owner()), spec.name());
        if (field == null) {
            if (sdk >= spec.sinceSdk()) {
                throw new NoSuchFieldException(spec.owner() + "." + spec.name());
            }
            return;
        }
        checkType(spec, field, types, loader);
    }

    private static void checkType(
            FieldSpec spec, Field field, Map<String, Class<?>> types, ClassLoader loader)
            throws ReflectiveOperationException {
        Class<?> expected = classOf(spec.types().get(0), types, loader);
        if (Modifier.isStatic(field.getModifiers())
                || !expected.isAssignableFrom(field.getType())) {
            throw new ReflectiveOperationException(
                    "Unexpected field type: " + spec.owner() + "." + spec.name());
        }
    }

    private static Field presentField(Class<?> owner, String name) {
        try {
            return Reflect.field(owner, name);
        } catch (NoSuchFieldException missing) {
            return null;
        }
    }

    private static Method findMethod(
            MethodSpec spec, Map<String, Class<?>> types, ClassLoader loader)
            throws ReflectiveOperationException {
        Class<?> owner = types.get(spec.owner());
        if (owner == null) return null;
        Method method;
        try {
            method =
                    owner.getDeclaredMethod(
                            spec.name(), parameters(spec.descriptor(), types, loader));
        } catch (NoSuchMethodException missing) {
            return null;
        }
        if (method.getReturnType() != void.class || Modifier.isStatic(method.getModifiers())) {
            throw new NoSuchMethodException("Unexpected method type: " + spec.name());
        }
        method.setAccessible(true);
        return method;
    }

    private static Class<?> find(ClassLoader loader, List<String> names) {
        for (String name : names) {
            try {
                return Class.forName(PREFIX + name, false, loader);
            } catch (ClassNotFoundException missing) {
                // Try the next name.
            }
        }
        return null;
    }

    /** Parameter types of a {@code (...)V} descriptor. */
    static Class<?>[] parameters(String descriptor, Map<String, Class<?>> types, ClassLoader loader)
            throws ClassNotFoundException {
        int end = descriptor.indexOf(')');
        if (!descriptor.startsWith("(") || !descriptor.substring(end + 1).equals("V")) {
            throw new IllegalArgumentException("Only void methods are supported: " + descriptor);
        }
        List<Class<?>> result = new ArrayList<>();
        int at = 1;
        while (at < end) {
            int next =
                    descriptor.charAt(at) == 'L' || descriptor.charAt(at) == '@'
                            ? descriptor.indexOf(';', at) + 1
                            : at + 1;
            result.add(classOf(descriptor.substring(at, next), types, loader));
            at = next;
        }
        return result.toArray(new Class<?>[0]);
    }

    /** Resolves a field descriptor; {@code @key;} names a type from the contract. */
    static Class<?> classOf(String descriptor, Map<String, Class<?>> types, ClassLoader loader)
            throws ClassNotFoundException {
        switch (descriptor) {
            case "Z":
                return boolean.class;
            case "I":
                return int.class;
            case "J":
                return long.class;
            case "F":
                return float.class;
            default:
                break;
        }
        if (descriptor.startsWith("@") && descriptor.endsWith(";")) {
            String key = descriptor.substring(1, descriptor.length() - 1);
            Class<?> type = types.get(key);
            if (type == null) throw new ClassNotFoundException("Unresolved contract type " + key);
            return type;
        }
        if (descriptor.startsWith("L") && descriptor.endsWith(";")) {
            String name = descriptor.substring(1, descriptor.length() - 1).replace('/', '.');
            return Class.forName(name, false, loader);
        }
        throw new IllegalArgumentException("Unsupported descriptor " + descriptor);
    }
}
