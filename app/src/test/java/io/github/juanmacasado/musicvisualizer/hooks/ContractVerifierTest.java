// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import static io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.Set;
import org.junit.Test;

/** Runs the verifier against the fake SystemUI classes in the test sources. */
public final class ContractVerifierTest {
    /** Delegates to the test class loader but pretends some classes do not exist. */
    private static ClassLoader hiding(String... names) {
        Set<String> hidden = Set.of(names);
        return new ClassLoader(ContractVerifierTest.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve)
                    throws ClassNotFoundException {
                if (hidden.contains(name)) throw new ClassNotFoundException(name);
                return super.loadClass(name, resolve);
            }
        };
    }

    @Test
    public void acceptsSystemUiShapedLikeYaap() throws Exception {
        ContractVerifier.Verified verified = ContractVerifier.verify(hiding(), 37);
        assertEquals(
                "com.android.systemui.media.NotificationMediaManager",
                verified.type(MEDIA).getName());
        for (MethodSpec spec : METHODS) {
            if (!spec.owner().equals(WINDOW_ROOT)) {
                assertNotNull(spec.name(), verified.method(spec.owner(), spec.name()));
            }
        }
        assertNull("absent optional root", verified.method(WINDOW_ROOT, ATTACHED));
        assertEquals(WINDOW_GUARDS.size(), verified.windowGuards().length);
    }

    @Test
    public void fallsBackToTheOlderMediaManager() throws Exception {
        ContractVerifier.Verified verified =
                ContractVerifier.verify(
                        hiding("com.android.systemui.media.NotificationMediaManager"), 37);
        assertEquals(
                "com.android.systemui.statusbar.NotificationMediaManager",
                verified.type(MEDIA).getName());
        assertNull("optional method absent there", verified.method(MEDIA, MEDIA_UPDATE));
    }

    @Test
    public void rejectsMissingClassesAndShadeRoots() {
        assertThrows(
                ClassNotFoundException.class,
                () ->
                        ContractVerifier.verify(
                                hiding("com.android.systemui.biometrics.UdfpsController"), 37));
        assertThrows(
                NoSuchMethodException.class,
                () ->
                        ContractVerifier.verify(
                                hiding("com.android.systemui.shade.NotificationShadeWindowView"),
                                37));
    }

    @Test
    public void parsesMethodDescriptors() throws Exception {
        Class<?>[] up =
                ContractVerifier.parameters(
                        "(JLandroid/view/View;IFFFFFJJZ)V",
                        java.util.Map.of(),
                        getClass().getClassLoader());
        assertEquals(11, up.length);
        assertEquals(long.class, up[0]);
        assertEquals(android.view.View.class, up[1]);
        assertEquals(boolean.class, up[10]);
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ContractVerifier.parameters(
                                "()I", java.util.Map.of(), getClass().getClassLoader()));
    }
}
