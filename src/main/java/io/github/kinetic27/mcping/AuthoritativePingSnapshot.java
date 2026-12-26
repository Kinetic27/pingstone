package io.github.kinetic27.mcping;

import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import java.lang.ref.WeakReference;

final class AuthoritativePingSnapshot {
    static final double MAX_SNAPSHOT_DISTANCE = 128.0D;
    private static final double MAX_DISTANCE_SQ = MAX_SNAPSHOT_DISTANCE * MAX_SNAPSHOT_DISTANCE;

    record Resolved(Vec3 origin, PingTarget target) {
    }

    private final Resolved captured;
    private final ResourceKey<Level> dimension;
    private final WeakReference<Entity> lockedTarget;

    private AuthoritativePingSnapshot(Resolved captured, ResourceKey<Level> dimension, Entity target) {
        this.captured = captured;
        this.dimension = dimension;
        this.lockedTarget = new WeakReference<>(target);
    }

    static AuthoritativePingSnapshot capture(ServerPlayer sender, Vec3 aim) {
        Vec3 eye = sender.getEyePosition();
        Vec3 end = eye.add(aim.scale(MAX_SNAPSHOT_DISTANCE));
        Resolved block = firstBlock(sender, eye, end);
        Vec3 visibleEnd = block == null ? end : block.origin();
        AABB searchBounds = new AABB(eye, visibleEnd).inflate(1.0D);
        Entity target = null;
        double closest = Double.POSITIVE_INFINITY;
        for (Entity candidate : sender.level().getEntities(sender, searchBounds, e -> canTarget(sender, e))) {
            AABB bounds = candidate.getBoundingBox();
            boolean drop = candidate instanceof ItemEntity;
            double distance = visibleHitDistanceSq(eye, visibleEnd, bounds, drop);
            // The bobbing model can extend past cover. Never lock a hidden stack through its expanded bounds.
            if (distance < closest && (!drop || firstBlock(sender, eye, bounds.getCenter()) == null)) {
                closest = distance;
                target = candidate;
            }
        }

        Resolved captured = block;
        if (target != null) {
            captured = new Resolved(target.getBoundingBox().getCenter(), PingTarget.NONE);
        } else if (block == null) {
            captured = new Resolved(end, PingTarget.NONE);
        }
        return new AuthoritativePingSnapshot(captured, sender.level().dimension(), target);
    }

    Resolved resolve(ServerPlayer sender) {
        Entity target = lockedTarget.get();
        ServerLevel level = sender.level();
        if (!dimension.equals(level.dimension())) {
            return new Resolved(captured.origin(), PingTarget.NONE);
        }
        if (target == null || target.level() != level
                || level.getEntity(target.getId()) != target || !canTarget(sender, target)) {
            return captured;
        }

        Vec3 eye = sender.getEyePosition();
        Vec3 center = target.getBoundingBox().getCenter();
        if (eye.distanceToSqr(center) > MAX_DISTANCE_SQ || firstBlock(sender, eye, center) != null) {
            return captured;
        }
        return new Resolved(center, new PingTarget.TrackedEntity(target.getId(), target.getUUID(),
                BuiltInRegistries.ENTITY_TYPE.getKey(target.getType())));
    }

    private static boolean canTarget(ServerPlayer sender, Entity entity) {
        return entity.isAlive() && !entity.isSpectator() && !entity.isInvisibleTo(sender)
            && (entity instanceof ItemEntity drop ? !drop.getItem().isEmpty() : entity.isPickable());
    }

    static double visibleHitDistanceSq(Vec3 eye, Vec3 visibleEnd, AABB bounds, boolean droppedItem) {
        if (eye.distanceToSqr(bounds.getCenter()) > MAX_DISTANCE_SQ) {
            return Double.POSITIVE_INFINITY;
        }
        // Dropped items spin and float above their quarter-block physics box.
        if (droppedItem) {
            bounds = bounds.inflate(0.125D, 0, 0.125D).expandTowards(0, 0.375D, 0);
        }
        if (bounds.contains(eye)) {
            return 0.0D;
        }
        Vec3 hit = bounds.clip(eye, visibleEnd).orElse(null);
        return hit == null ? Double.POSITIVE_INFINITY : eye.distanceToSqr(hit);
    }

    private static Resolved firstBlock(ServerPlayer sender, Vec3 eye, Vec3 end) {
        ServerLevel level = sender.level();
        ClipContext context = new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, sender);
        return BlockGetter.traverseBlocks(eye, end, context, (clip, pos) -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(
                    SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
            if (chunk == null) {
                // Stop at the unloaded boundary without requesting a chunk ticket.
                BlockHitResult boundary = Shapes.block().clip(eye, end, pos);
                return boundary == null ? null : new Resolved(boundary.getLocation(), PingTarget.NONE);
            }
            BlockState state = chunk.getBlockState(pos);
            if (state.isAir()) {
                return null;
            }
            BlockHitResult hit = clip.getBlockShape(state, level, pos).clip(eye, end, pos);
            return hit == null ? null : new Resolved(hit.getLocation(),
                    new PingTarget.Block(BuiltInRegistries.BLOCK.getKey(state.getBlock())));
        }, clip -> null);
    }
}
