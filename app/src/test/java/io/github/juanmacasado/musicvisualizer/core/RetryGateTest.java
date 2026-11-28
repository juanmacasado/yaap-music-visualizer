// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class RetryGateTest {
    @Test
    public void waitsAfterEachFailure() {
        RetryGate gate = new RetryGate(30000);
        assertTrue("first attempt allowed right after boot", gate.allows(0));
        gate.fail(1000);
        assertFalse(gate.allows(1000));
        assertFalse(gate.allows(30999));
        assertTrue(gate.allows(31000));
        gate.fail(40000);
        assertFalse("a new failure restarts the delay", gate.allows(41000));
    }
}
