// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.function.Consumer;
import org.junit.Test;

public final class LockscreenGateTest {
    /** A lock screen where every signal is safe; tests change one value at a time. */
    private static class Fake implements LockscreenSignals {
        boolean effectsEnabled = true, mediaAllowed = true, screenOff, fingerHooked;
        boolean windowVisible = true, hasWindow = true, hasScrim = true, hasUdfps = true;
        boolean userSwitched, keyguardShowing = true, bouncerView, scrimScreenOn = true;
        boolean bouncerToGone, occlude, toFullShade, udfpsFinger;
        int statusBarState = 1;
        String guard;
        String scrimState = "KEYGUARD";
        float bouncerHidden = 1f, frontAlpha = 0f;

        /** Signals the gate read, to check that later ones stay untouched. */
        int reads;

        private <T> T read(T value) {
            reads++;
            return value;
        }

        @Override
        public boolean effectsEnabled() {
            return read(effectsEnabled);
        }

        @Override
        public boolean mediaAllowed() {
            return read(mediaAllowed);
        }

        @Override
        public boolean screenOffBroadcast() {
            return read(screenOff);
        }

        @Override
        public boolean fingerDownHooked() {
            return read(fingerHooked);
        }

        @Override
        public boolean windowVisible() {
            return read(windowVisible);
        }

        @Override
        public boolean hasWindowState() {
            return read(hasWindow);
        }

        @Override
        public boolean hasScrimController() {
            return read(hasScrim);
        }

        @Override
        public boolean hasUdfpsController() {
            return read(hasUdfps);
        }

        @Override
        public boolean userSwitched() {
            return read(userSwitched);
        }

        @Override
        public boolean keyguardShowing() {
            return read(keyguardShowing);
        }

        @Override
        public int statusBarState() {
            return read(statusBarState);
        }

        @Override
        public String activeWindowGuard() {
            return read(guard);
        }

        @Override
        public boolean bouncerViewVisible() {
            return read(bouncerView);
        }

        @Override
        public String scrimState() {
            return read(scrimState);
        }

        @Override
        public boolean scrimScreenOn() {
            return read(scrimScreenOn);
        }

        @Override
        public boolean bouncerToGoneTransition() {
            return read(bouncerToGone);
        }

        @Override
        public boolean occludeAnimation() {
            return read(occlude);
        }

        @Override
        public boolean transitionToFullShade() {
            return read(toFullShade);
        }

        @Override
        public float bouncerHiddenFraction() {
            return read(bouncerHidden);
        }

        @Override
        public float frontScrimAlpha() {
            return read(frontAlpha);
        }

        @Override
        public boolean udfpsFingerDown() {
            return read(udfpsFinger);
        }
    }

    private static String block(Consumer<Fake> change) throws ReflectiveOperationException {
        Fake fake = new Fake();
        change.accept(fake);
        return LockscreenGate.blockReason(fake);
    }

    @Test
    public void safeLockScreenAllowsTheOverlay() throws ReflectiveOperationException {
        Fake fake = new Fake();
        assertNull(LockscreenGate.blockReason(fake));
        assertEquals("every signal is consulted", 21, fake.reads);
    }

    @Test
    public void eachUnsafeSignalBlocksOnItsOwn() throws ReflectiveOperationException {
        assertEquals("options or user disabled", block(f -> f.effectsEnabled = false));
        assertEquals("lock screen privacy settings hide media", block(f -> f.mediaAllowed = false));
        assertEquals("screen off broadcast", block(f -> f.screenOff = true));
        assertEquals("finger down", block(f -> f.fingerHooked = true));
        assertEquals("window hidden or detached", block(f -> f.windowVisible = false));
        assertEquals("missing window state", block(f -> f.hasWindow = false));
        assertEquals("missing scrim controller", block(f -> f.hasScrim = false));
        assertEquals("missing UDFPS controller", block(f -> f.hasUdfps = false));
        assertEquals("user switched", block(f -> f.userSwitched = true));
        assertEquals("window state: keyguard not showing", block(f -> f.keyguardShowing = false));
        assertEquals("window state: statusBarState=0", block(f -> f.statusBarState = 0));
        assertEquals("window state: statusBarState=2", block(f -> f.statusBarState = 2));
        assertEquals("window state: bouncerShowing", block(f -> f.guard = "bouncerShowing"));
        assertEquals("bouncer view visible", block(f -> f.bouncerView = true));
        assertEquals("scrim state=UNLOCKED", block(f -> f.scrimState = "UNLOCKED"));
        assertEquals("scrim state=null", block(f -> f.scrimState = "null"));
        assertEquals("scrim reports screen off", block(f -> f.scrimScreenOn = false));
        assertEquals("bouncer transition", block(f -> f.bouncerToGone = true));
        assertEquals("occlusion transition", block(f -> f.occlude = true));
        assertEquals("shade transition", block(f -> f.toFullShade = true));
        assertEquals("bouncer hidden fraction=0.5", block(f -> f.bouncerHidden = .5f));
        assertEquals("front scrim alpha=0.2", block(f -> f.frontAlpha = .2f));
        assertEquals("UDFPS reports finger down", block(f -> f.udfpsFinger = true));
    }

    @Test
    public void unknownValuesBlock() throws ReflectiveOperationException {
        assertEquals("bouncer hidden fraction=NaN", block(f -> f.bouncerHidden = Float.NaN));
        assertEquals("front scrim alpha=NaN", block(f -> f.frontAlpha = Float.NaN));
        assertNull("tiny alpha within tolerance", block(f -> f.frontAlpha = .001f));
    }

    @Test
    public void firstBlockerWinsAndLaterSignalsAreNotRead() throws ReflectiveOperationException {
        Fake fake = new Fake();
        fake.screenOff = true;
        fake.scrimScreenOn = false;
        assertEquals("screen off broadcast", LockscreenGate.blockReason(fake));
        assertEquals("nothing after the screen-off check is read", 3, fake.reads);
    }

    @Test
    public void readFailuresPropagate() {
        Fake failing =
                new Fake() {
                    @Override
                    public String scrimState() {
                        throw new IllegalStateException("field changed type");
                    }
                };
        assertThrows(IllegalStateException.class, () -> LockscreenGate.blockReason(failing));
        assertTrue(failing.reads > 0);
    }
}
