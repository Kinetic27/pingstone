package io.github.kinetic27.mcping;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;

// A press can precede the next vanilla movement packet. Only send the aim, never a world position or target ID.
public record ServerboundPingSnapshot(float yaw, float pitch) {
    static final StreamCodec<FriendlyByteBuf, ServerboundPingSnapshot> CODEC = StreamCodec.ofMember(
        (message, buffer) -> buffer.writeFloat(message.yaw).writeFloat(message.pitch),
        buffer -> {
            float yaw = buffer.readFloat();
            float pitch = buffer.readFloat();
            if (!Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(pitch) > 90) {
                throw new DecoderException("Invalid ping aim");
            }
            return new ServerboundPingSnapshot(yaw, pitch);
        });

    public static void handle(ServerboundPingSnapshot message, CustomPayloadEvent.Context context) {
        ServerPlayer sender = context.getSender();
        if (sender == null) {
            return;
        }

        PingSessions.begin(sender, Vec3.directionFromRotation(message.pitch, Mth.wrapDegrees(message.yaw)));
    }
}
