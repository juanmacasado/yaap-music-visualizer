// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import android.graphics.Rect;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.core.TargetPolicy;
import io.github.juanmacasado.musicvisualizer.log.ModuleLog;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Legacy API is intentional: compatible with the installed Vector 2.2 legacy bridge. */
public final class EntryPoint implements IXposedHookLoadPackage {
    private static final String PREFIX = Constants.SYSTEMUI_PACKAGE + ".";
    // Vector constructs this entry point during Zygote specialization, before a main Looper exists.
    private Handler main;
    private final List<XC_MethodHook.Unhook> hooks = new ArrayList<>();
    private VisualizerRuntime runtime;
    private ViewGroup pendingRoot;
    private Object window, scrim, udfps, mediaManager;
    private boolean finger, installed;
    private volatile boolean disabled;
    private String[] windowGuards;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (installed
                || !Constants.SYSTEMUI_PACKAGE.equals(p.packageName)
                || !p.packageName.equals(p.processName)) return;
        installed = true;
        if (!TargetPolicy.isSupportedFamily(Build.VERSION.SDK_INT, Build.FINGERPRINT)) {
            ModuleLog.i("Unsupported ROM or device; no hooks installed");
            return;
        }
        try {
            ClassLoader loader = p.classLoader;
            Class<?> windowClass = type(loader, "shade.NotificationShadeWindowControllerImpl");
            Class<?> stateClass = type(loader, "shade.NotificationShadeWindowState");
            Class<?> mediaClass = mediaManagerType(loader);
            Class<?> scrimClass = type(loader, "statusbar.phone.ScrimController");
            Class<?> udfpsClass = type(loader, "biometrics.UdfpsController");
            Class<?> paramsClass = type(loader, "biometrics.shared.model.UdfpsOverlayParams");
            HookContract.requireField(windowClass, "mCurrentState", stateClass);
            HookContract.requireField(windowClass, "mWindowRootView", ViewGroup.class);
            HookContract.requireField(mediaClass, "mMediaController", MediaController.class);
            HookContract.requireField(mediaClass, "mMediaMetadata", MediaMetadata.class);
            windowGuards = HookContract.windowGuards(stateClass, Build.VERSION.SDK_INT);
            HookContract.requireField(
                    scrimClass, "mState", type(loader, "statusbar.phone.ScrimState"));
            require(
                    scrimClass,
                    boolean.class,
                    "mScreenOn",
                    "mIsBouncerToGoneTransitionRunning",
                    "mOccludeAnimationPlaying",
                    "mTransitioningToFullShade");
            require(scrimClass, float.class, "mBouncerHiddenFraction", "mInFrontAlpha");
            HookContract.requireField(udfpsClass, "mOnFingerDown", boolean.class);
            HookContract.requireField(udfpsClass, "mOverlayParams", paramsClass);
            HookContract.requireField(paramsClass, "sensorBounds", Rect.class);
            require(
                    paramsClass,
                    int.class,
                    "rotation",
                    "naturalDisplayWidth",
                    "naturalDisplayHeight");
            Method apply = method(windowClass, "apply", stateClass);
            Method rootAttach = attachMethod(loader, "scene.ui.view.WindowRootView");
            Method shadeRootAttach = attachMethod(loader, "shade.NotificationShadeWindowView");
            if (rootAttach == null && shadeRootAttach == null)
                throw new NoSuchMethodException("Shade window attachment");
            Method mediaUpdate = optionalMethod(mediaClass, "dispatchUpdateMediaMetaData");
            Method scrimUpdate = method(scrimClass, "updateScrims");
            Method scrimApply = method(scrimClass, "applyAndDispatchState");
            Method fingerDown =
                    method(
                            udfpsClass,
                            "onFingerDown",
                            long.class,
                            int.class,
                            float.class,
                            float.class,
                            float.class,
                            float.class,
                            float.class,
                            long.class,
                            long.class,
                            boolean.class);
            Method fingerUp =
                    method(
                            udfpsClass,
                            "onFingerUp",
                            long.class,
                            View.class,
                            int.class,
                            float.class,
                            float.class,
                            float.class,
                            float.class,
                            float.class,
                            long.class,
                            long.class,
                            boolean.class);
            // Verify everything before registering any callback; partial registration is rolled
            // back.
            hook(
                    apply,
                    new Callback() {
                        @Override
                        void run(MethodHookParam q) throws ReflectiveOperationException {
                            window = q.thisObject;
                            if (runtime != null) runtime.state(q.args[0]);
                            else if (Reflect.get(window, "mWindowRootView")
                                    instanceof ViewGroup root) queueAttach(root);
                        }
                    },
                    true);
            Callback attached =
                    new Callback() {
                        @Override
                        void run(MethodHookParam q) {
                            queueAttach((ViewGroup) q.thisObject);
                        }
                    };
            if (rootAttach != null) hook(rootAttach, attached, false);
            if (shadeRootAttach != null) hook(shadeRootAttach, attached, false);
            if (mediaUpdate != null)
                observe(
                        mediaUpdate,
                        owner -> {
                            mediaManager = owner;
                            updateMedia();
                        });
            Callback scrimChanged =
                    new Callback() {
                        @Override
                        void run(MethodHookParam q) {
                            scrim = q.thisObject;
                            if (runtime != null) runtime.scrim(scrim);
                        }
                    };
            hook(scrimUpdate, scrimChanged, true);
            hook(scrimApply, scrimChanged, true);
            hook(
                    fingerDown,
                    new Callback() {
                        @Override
                        void run(MethodHookParam q) {
                            udfps = q.thisObject;
                            finger = true;
                            updateUdfps();
                        }
                    },
                    true);
            hook(
                    fingerUp,
                    new Callback() {
                        @Override
                        void run(MethodHookParam q) throws ReflectiveOperationException {
                            udfps = q.thisObject;
                            finger = Reflect.bool(udfps, "mOnFingerDown");
                            updateUdfps();
                        }
                    },
                    false);
            constructors(
                    windowClass,
                    owner -> {
                        window = owner;
                        updateState();
                    });
            constructors(
                    mediaClass,
                    owner -> {
                        mediaManager = owner;
                        updateMedia();
                    });
            constructors(
                    scrimClass,
                    owner -> {
                        scrim = owner;
                        if (runtime != null) runtime.scrim(scrim);
                    });
            constructors(
                    udfpsClass,
                    owner -> {
                        udfps = owner;
                        finger = Reflect.bool(udfps, "mOnFingerDown");
                        updateUdfps();
                    });
            // Sensor geometry can change after display-mode/resolution updates.
            for (Method m : udfpsClass.getDeclaredMethods())
                if (m.getName().equals("updateOverlayParams"))
                    hook(
                            m,
                            new Callback() {
                                @Override
                                void run(MethodHookParam q) {
                                    udfps = q.thisObject;
                                    updateUdfps();
                                }
                            },
                            false);
            ModuleLog.i("Hooks registered; features default OFF; runtime unvalidated");
        } catch (Throwable e) {
            disable(e);
            unhookAll();
        }
    }

    private void queueAttach(ViewGroup root) {
        if (disabled || runtime != null || pendingRoot == root) return;
        pendingRoot = root;
        main.post(() -> {
            if (pendingRoot != root) return;
            pendingRoot = null;
            try {
                attach(root);
            } catch (Throwable error) {
                disable(error);
            }
        });
    }

    private void attach(ViewGroup root) {
        if (disabled
                || !root.isAttachedToWindow()
                || root.getDisplay() == null
                || root.getDisplay().getDisplayId() != android.view.Display.DEFAULT_DISPLAY) return;
        if (runtime != null && !runtime.isClosed()) return;
        VisualizerRuntime next =
                new VisualizerRuntime(
                        root,
                        windowGuards,
                        () -> disable(new IllegalStateException("Runtime guard failed")));
        runtime = next;
        ModuleLog.i("SystemUI root attached; waiting for configuration");
        root.addOnAttachStateChangeListener(
                new View.OnAttachStateChangeListener() {
                    @Override
                    public void onViewAttachedToWindow(View v) {}

                    @Override
                    public void onViewDetachedFromWindow(View v) {
                        root.removeOnAttachStateChangeListener(this);
                        next.close();
                        if (runtime == next) runtime = null;
                    }
                });
        updateState();
        if (scrim != null) next.scrim(scrim);
        updateUdfps();
        updateMedia();
    }

    private void updateState() {
        if (runtime == null || window == null) return;
        try {
            runtime.state(Reflect.get(window, "mCurrentState"));
        } catch (Throwable e) {
            disable(e);
        }
    }

    private void updateUdfps() {
        if (runtime != null && udfps != null) runtime.udfps(udfps, finger);
    }

    private void updateMedia() {
        if (runtime != null && mediaManager != null) runtime.mediaSource(mediaManager);
    }

    private void disable(Throwable e) {
        if (disabled) return;
        disabled = true;
        ModuleLog.e("Disabled for this SystemUI process", e);
        VisualizerRuntime failed = runtime;
        runtime = null;
        if (failed != null)
            try {
                failed.hideNow();
            } catch (Throwable ignored) {
            }
        Handler dispatcher = main;
        if (dispatcher == null) return;
        dispatcher.post(() -> {
            try {
                if (failed != null) failed.close();
            } catch (Throwable closeError) {
                ModuleLog.e("Cleanup failed", closeError);
            } finally {
                unhookAll();
            }
        });
    }

    private void unhookAll() {
        for (XC_MethodHook.Unhook hook : hooks)
            try {
                hook.unhook();
            } catch (Throwable ignored) {
            }
        hooks.clear();
    }

    private abstract class Callback extends XC_MethodHook {
        abstract void run(MethodHookParam q) throws Throwable;

        private void dispatch(MethodHookParam q) {
            if (disabled) return;
            Looper mainLooper = Looper.getMainLooper();
            if (mainLooper == null) return;
            // Security signals may only mutate the UI synchronously on SystemUI's main looper.
            if (Looper.myLooper() != mainLooper) {
                String methodName =
                        q.method.getDeclaringClass().getSimpleName() + "." + q.method.getName();
                new Handler(mainLooper)
                        .post(() ->
                                disable(
                                        new IllegalStateException(
                                                "Unexpected hook thread: " + methodName)));
                return;
            }
            if (main == null) main = new Handler(mainLooper);
            if (q.hasThrowable()) {
                disable(q.getThrowable());
                return;
            }
            try {
                run(q);
            } catch (Throwable e) {
                disable(e);
            }
        }

        @Override
        protected void afterHookedMethod(MethodHookParam q) {
            dispatch(q);
        }
    }

    private void hook(Method method, Callback callback, boolean before) {
        registered(
                XposedBridge.hookMethod(
                        method,
                        before
                                ? new XC_MethodHook() {
                                    @Override
                                    protected void beforeHookedMethod(MethodHookParam q) {
                                        callback.dispatch(q);
                                    }

                                    @Override
                                    protected void afterHookedMethod(MethodHookParam q) {
                                        callback.dispatch(q);
                                    }
                                }
                                : callback));
    }

    private void registered(XC_MethodHook.Unhook unhook) {
        if (unhook == null) throw new IllegalStateException("Vector rejected hook registration");
        hooks.add(unhook);
    }

    private interface OwnerObserver {
        void accept(Object owner) throws Throwable;
    }

    private XC_MethodHook observation(OwnerObserver observer) {
        return new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (param.hasThrowable()) return;
                Looper mainLooper = Looper.getMainLooper();
                if (mainLooper == null) return;
                // A method parameter object belongs to Vector. Only retain the owner.
                Object owner = param.thisObject;
                Runnable deliver =
                        () -> {
                            if (disabled) return;
                            if (main == null) main = new Handler(mainLooper);
                            try {
                                observer.accept(owner);
                            } catch (Throwable error) {
                                disable(error);
                            }
                        };
                if (Looper.myLooper() == mainLooper) deliver.run();
                else new Handler(mainLooper).post(deliver);
            }
        };
    }

    private void observe(Method method, OwnerObserver observer) {
        registered(XposedBridge.hookMethod(method, observation(observer)));
    }

    private void constructors(Class<?> type, OwnerObserver observer) {
        XC_MethodHook callback = observation(observer);
        for (Constructor<?> c : type.getDeclaredConstructors())
            registered(XposedBridge.hookMethod(c, callback));
    }

    private static Class<?> type(ClassLoader l, String name) throws ClassNotFoundException {
        return Class.forName(PREFIX + name, false, l);
    }

    private static Class<?> mediaManagerType(ClassLoader loader) throws ClassNotFoundException {
        try {
            return type(loader, "media.NotificationMediaManager");
        } catch (ClassNotFoundException missing) {
            return type(loader, "statusbar.NotificationMediaManager");
        }
    }

    private static void require(Class<?> owner, Class<?> type, String... names)
            throws ReflectiveOperationException {
        for (String name : names) HookContract.requireField(owner, name, type);
    }

    private static Method method(Class<?> c, String name, Class<?>... args)
            throws NoSuchMethodException {
        Method m = c.getDeclaredMethod(name, args);
        if (m.getReturnType() != void.class
                || java.lang.reflect.Modifier.isStatic(m.getModifiers()))
            throw new NoSuchMethodException("Unexpected method type: " + name);
        m.setAccessible(true);
        return m;
    }

    private static Method optionalMethod(Class<?> owner, String name) {
        try {
            return method(owner, name);
        } catch (NoSuchMethodException missing) {
            return null;
        }
    }

    private static Method attachMethod(ClassLoader loader, String name)
            throws ReflectiveOperationException {
        try {
            Class<?> root = type(loader, name);
            if (!ViewGroup.class.isAssignableFrom(root))
                throw new ReflectiveOperationException("Unexpected shade root");
            return optionalMethod(root, "onAttachedToWindow");
        } catch (ClassNotFoundException missing) {
            return null;
        }
    }
}
