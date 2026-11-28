// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import org.junit.Test;

public final class EntryPointBootTest {
    /**
     * Unit tests run against android.jar stubs, which throw on use. Constructing the entry point
     * here catches any Android service or Looper access before Vector has a main Looper.
     */
    @Test
    public void constructsWithoutAndroidRuntime() {
        new EntryPoint();
    }
}
