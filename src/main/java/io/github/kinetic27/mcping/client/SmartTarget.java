package io.github.kinetic27.mcping.client;

import io.github.kinetic27.mcping.PingTarget;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.regex.Pattern;

final class SmartTarget {
    private static final double MAX_DISTANCE_SQ = 128.0D * 128.0D;
    private static final Pattern UNSAFE_TEXT = Pattern.compile("§.?|[\\p{Cc}\\p{Cf}\\p{Cs}\\p{Zl}\\p{Zp}]");

    private final Vec3 origin;
    private ItemStack icon = ItemStack.EMPTY;
    private Component name = Component.empty();
    private PingTarget.TrackedEntity tracked;
    private Vec3 position;
    private Vec3 previousCenter;
    private Vec3 currentCenter;
    private int sampledTick;

    SmartTarget(PingTarget target, Vec3 origin) {
        this.origin = origin;
        this.position = origin;
        if (target instanceof PingTarget.Block block) {
            Block value = BuiltInRegistries.BLOCK.getOptional(block.id()).orElse(null);
            if (value != null) {
                name = value.getName();
                if (value.asItem() != Items.AIR) {
                    icon = value.asItem().getDefaultInstance();
                }
            }
        } else if (target instanceof PingTarget.TrackedEntity entity) {
            BuiltInRegistries.ENTITY_TYPE.getOptional(entity.type()).ifPresent(type -> {
                name = type.getDescription();
                tracked = entity;
            });
        }
    }

    Vec3 position(LocalPlayer viewer, float partialTick, boolean trackEntities) {
        if (tracked == null || (!trackEntities && currentCenter != null)) {
            return trackEntities ? position : origin;
        }

        Entity entity = viewer.level().getEntity(tracked.id());
        if (!trackEntities && !(entity instanceof ItemEntity)) {
            return origin;
        }
        if (entity == null || entity.level() != viewer.level() || !entity.isAlive() || entity.isSpectator()
                || !tracked.uuid().equals(entity.getUUID()) || !tracked.type().equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))
                || entity.isInvisibleTo(viewer) || (entity instanceof ItemEntity drop && drop.getItem().isEmpty())) {
            tracked = null;
            return position;
        }

        // Interpolate only between approved samples, never toward an unchecked live position.
        if (currentCenter == null || sampledTick != viewer.tickCount) {
            Vec3 center = entity.getBoundingBox().getCenter();
            Vec3 eye = viewer.getEyePosition();
            if (eye.distanceToSqr(center) > MAX_DISTANCE_SQ || !visible(viewer, eye, center)) {
                tracked = null;
                return position;
            }
            if (currentCenter == null) {
                resolveName(entity);
                if (!trackEntities) {
                    // Identify a visible drop once, but leave the pin at its original position.
                    tracked = null;
                    return origin;
                }
            }
            previousCenter = currentCenter != null && sampledTick + 1 == viewer.tickCount
                    && currentCenter.distanceToSqr(center) <= 16.0D ? currentCenter : center;
            currentCenter = center;
            sampledTick = viewer.tickCount;
        }
        position = previousCenter.lerp(currentCenter, partialTick);
        return position;
    }

    private void resolveName(Entity entity) {
        Component label;
        if (entity instanceof ItemEntity drop) {
            icon = drop.getItem().copy();
            label = icon.getHoverName();
        } else {
            label = entity instanceof Player ? entity.getName() : entity.getCustomName();
        }
        if (label != null) {
            String plain = UNSAFE_TEXT.matcher(label.getString(64)).replaceAll("").strip();
            if (!plain.isBlank()) {
                name = Component.literal(icon.getCount() > 1 ? plain + " ×" + icon.getCount() : plain);
            }
        }
    }

    private static boolean visible(LocalPlayer viewer, Vec3 eye, Vec3 center) {
        Level level = viewer.level();
        ClipContext context = new ClipContext(eye, center, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, viewer);
        return BlockGetter.traverseBlocks(eye, center, context, (clip, pos) -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(
                    SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
            if (chunk == null) {
                return false;
            }
            BlockState state = chunk.getBlockState(pos);
            if (!state.isAir() && clip.getBlockShape(state, level, pos).clip(eye, center, pos) != null) {
                return false;
            }
            return null;
        }, clip -> true);
    }

    Component name() {
        return name;
    }

    ItemStack icon() {
        return icon;
    }
}
