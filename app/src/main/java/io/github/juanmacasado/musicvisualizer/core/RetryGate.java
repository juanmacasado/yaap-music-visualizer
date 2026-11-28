// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.core;

/** Spaces out retries after a failure. Not thread-safe; use it from one thread. */
public final class RetryGate {
    private final long delayMillis;
    private boolean failed;
    private long failedAt;

    public RetryGate(long delayMillis) {
        if (delayMillis < 0) throw new IllegalArgumentException("delay");
        this.delayMillis = delayMillis;
    }

    public boolean allows(long nowMillis) {
        return !failed || nowMillis - failedAt >= delayMillis;
    }

    public void fail(long nowMillis) {
        failed = true;
        failedAt = nowMillis;
    }
}
