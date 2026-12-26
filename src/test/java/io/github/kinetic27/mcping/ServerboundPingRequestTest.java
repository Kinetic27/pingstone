package io.github.kinetic27.mcping;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static io.github.kinetic27.mcping.AuthoritativePingSnapshot.visibleHitDistanceSq;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerboundPingRequestTest {
    private static final Vec3 EYE = new Vec3(0.0D, 1.6D, 0.0D);
    private static final Vec3 LOOK_END = new Vec3(0.0D, 1.6D, 128.0D);
    private static final AABB TARGET = new AABB(-0.5D, 0.5D, 7.5D, 0.5D, 2.5D, 8.5D);

    @Test
    void lockedTargetMustIntersectLookRay() {
        AABB offAxisTarget = new AABB(4.0D, 0.0D, 8.0D, 5.0D, 2.0D, 9.0D);
        assertEquals(Double.POSITIVE_INFINITY, visibleHitDistanceSq(EYE, LOOK_END, offAxisTarget));
    }

    @Test
    void lockedTargetUsesNearestVisibleFace() {
        assertEquals(7.5D * 7.5D, visibleHitDistanceSq(EYE, LOOK_END, TARGET));
        Vec3 fartherBlock = new Vec3(0.0D, 1.6D, 16.0D);
        assertEquals(7.5D * 7.5D, visibleHitDistanceSq(EYE, fartherBlock, TARGET));
    }

    @Test
    void lockedTargetRejectsOccludedAimHit() {
        Vec3 closerBlock = new Vec3(0.0D, 1.6D, 4.0D);
        Vec3 flushBlock = new Vec3(0.0D, 1.6D, 7.5D);
        assertEquals(Double.POSITIVE_INFINITY, visibleHitDistanceSq(EYE, closerBlock, TARGET));
        assertEquals(Double.POSITIVE_INFINITY, visibleHitDistanceSq(EYE, flushBlock, TARGET));
    }

    @Test
    void centerMustStayWithinRangeEvenWhenNearFaceIntersectsRay() {
        AABB atLimit = new AABB(-0.5D, 0.6D, 127.5D, 0.5D, 2.6D, 128.5D);
        AABB beyondLimit = new AABB(-0.5D, 0.6D, 127.6D, 0.5D, 2.6D, 128.6D);
        assertEquals(127.5D * 127.5D, visibleHitDistanceSq(EYE, LOOK_END, atLimit));
        assertEquals(Double.POSITIVE_INFINITY, visibleHitDistanceSq(EYE, LOOK_END, beyondLimit));
    }

    @Test
    void eyeInsideTargetCountsAsImmediateHit() {
        assertEquals(0.0D, visibleHitDistanceSq(TARGET.getCenter(), LOOK_END, TARGET));
    }
}
