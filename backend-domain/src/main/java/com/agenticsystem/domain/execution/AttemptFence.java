package com.agenticsystem.domain.execution;

import java.util.concurrent.atomic.AtomicLong;

public final class AttemptFence {
    private final AtomicLong latestFence = new AtomicLong(0L);

    public long latest() {
        return latestFence.get();
    }

    public boolean accept(long incomingFence) {
        if (incomingFence <= 0) {
            return false;
        }

        for (;;) {
            long current = latestFence.get();
            if (incomingFence <= current) {
                return false;
            }
            if (latestFence.compareAndSet(current, incomingFence)) {
                return true;
            }
        }
    }
}
