package io.github.kinetic27.mcping;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PingRateLimitTest {
    private final PingRateLimit limit = new PingRateLimit();

    private void sendSixByTick40() {
        for (int tick = 0; tick <= 40; tick += 8) {
            assertEquals(0, limit.blockedTicks(tick));
            assertTrue(limit.trySend(tick, 8, true));
        }
        assertEquals(100, limit.blockedTicks(40));
    }

    @Test
    void sixthSendSucceedsAndRepeatedAttemptsDoNotExtendTheBlock() {
        sendSixByTick40();
        assertFalse(limit.trySend(48, 8, true));
        assertFalse(limit.trySend(139, 8, true));
        assertEquals(1, limit.blockedTicks(139));
        assertEquals(0, limit.blockedTicks(140));
        assertTrue(limit.trySend(140, 8, true));
        assertEquals(0, limit.blockedTicks(140));
    }

    @Test
    void rollingWindowDropsOnlySendsAtLeastOneHundredTicksOld() {
        for (int tick = 0; tick <= 40; tick += 10) {
            assertTrue(limit.trySend(tick, 8, true));
        }
        assertTrue(limit.trySend(100, 8, true));
        assertEquals(0, limit.blockedTicks(100));
        assertTrue(limit.trySend(109, 8, true));
        assertEquals(100, limit.blockedTicks(109));
    }

    @Test
    void cooldownRejectionsDoNotCountOrMoveTheNextSend() {
        assertTrue(limit.trySend(0, 8, true));
        for (int tick = 1; tick < 8; tick++) {
            assertFalse(limit.trySend(tick, 8, true));
            assertEquals(0, limit.blockedTicks(tick));
        }
        assertTrue(limit.trySend(8, 8, true));
        assertEquals(0, limit.blockedTicks(8));
    }

    @Test
    void zeroCooldownAllowsSameTickSendsAndOnlyCountsEnabledBursts() {
        for (int i = 0; i < 6; i++) {
            assertTrue(limit.trySend(10, 0, true));
        }
        assertFalse(limit.trySend(10, 0, true));
        for (int i = 0; i < 7; i++) {
            assertTrue(limit.trySend(10, 0, false));
        }
        assertEquals(0, limit.blockedTicks(10));
        for (int i = 0; i < 6; i++) {
            assertTrue(limit.trySend(10, 0, true));
        }
        assertEquals(100, limit.blockedTicks(10));
    }

    @Test
    void ordinaryCooldownCanOutlastTheBurstBlock() {
        for (int tick = 0; tick <= 32; tick += 8) {
            assertTrue(limit.trySend(tick, 8, true));
        }
        assertTrue(limit.trySend(40, 200, true));
        assertEquals(100, limit.blockedTicks(40));
        assertEquals(0, limit.blockedTicks(140));
        assertFalse(limit.trySend(140, 200, true));
        assertTrue(limit.trySend(240, 200, true));
    }

    @Test
    void disablingDuringCooldownClearsTheBlockButKeepsTheCooldown() {
        sendSixByTick40();
        assertFalse(limit.trySend(41, 8, false));
        assertEquals(0, limit.blockedTicks(41));
        assertTrue(limit.trySend(48, 8, true));
    }

    @Test
    void disablingClearsPartialHistoryAndDisabledSendsDoNotCount() {
        for (int tick = 0; tick <= 32; tick += 8) {
            assertTrue(limit.trySend(tick, 8, true));
        }
        assertTrue(limit.trySend(40, 8, false));
        assertFalse(limit.trySend(47, 8, true));
        for (int tick = 48; tick <= 80; tick += 8) {
            assertTrue(limit.trySend(tick, 8, true));
        }
        assertEquals(0, limit.blockedTicks(80));
        assertTrue(limit.trySend(88, 8, true));
        assertEquals(100, limit.blockedTicks(88));
    }

    @Test
    void onePlayersBurstDoesNotRestrictAnotherPlayer() {
        PingRateLimit other = new PingRateLimit();
        sendSixByTick40();
        assertTrue(other.trySend(40, 8, true));
        assertFalse(limit.trySend(48, 8, true));
        assertTrue(other.trySend(48, 8, true));
    }
}
