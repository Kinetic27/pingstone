package io.github.kinetic27.mcping;

import java.util.ArrayDeque;

final class PingRateLimit {
    private static final int WINDOW_TICKS = 100;
    private static final int BURST_LIMIT = 6;

    private final ArrayDeque<Long> recent = new ArrayDeque<>(BURST_LIMIT);
    private long nextSend;
    private long blockedUntil;

    boolean trySend(long now, int cooldownTicks, boolean burstEnabled) {
        if (!burstEnabled) {
            recent.clear();
            blockedUntil = 0;
        }
        if (now < nextSend || now < blockedUntil) {
            return false;
        }

        nextSend = now + cooldownTicks;
        if (burstEnabled) {
            while (!recent.isEmpty() && recent.getFirst() <= now - WINDOW_TICKS) {
                recent.removeFirst();
            }
            recent.addLast(now);
            if (recent.size() == BURST_LIMIT) {
                blockedUntil = now + WINDOW_TICKS;
                recent.clear();
            }
        }
        return true;
    }

    int blockedTicks(long now) {
        return (int) Math.max(0L, blockedUntil - now);
    }
}
