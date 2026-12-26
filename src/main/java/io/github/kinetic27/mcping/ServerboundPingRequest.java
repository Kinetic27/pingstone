package io.github.kinetic27.mcping;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.PacketDistributor;

public record ServerboundPingRequest(PingType type) {
    public static void encode(ServerboundPingRequest message, FriendlyByteBuf buffer) {
        PingType.STREAM_CODEC.encode(buffer, message.type);
    }

    public static ServerboundPingRequest decode(FriendlyByteBuf buffer) {
        return new ServerboundPingRequest(PingType.STREAM_CODEC.decode(buffer));
    }

    public static void handle(ServerboundPingRequest message, CustomPayloadEvent.Context context) {
        ServerPlayer sender = context.getSender();
        if (sender == null) {
            return;
        }

        var resolved = PingSessions.confirm(sender);
        if (resolved == null) {
            return;
        }

        Vec3 origin = resolved.origin();
        var level = sender.level();
        var outbound = new ClientboundPingEvent(message.type, origin.x, origin.y, origin.z,
            sender.getGameProfile().name(), level.dimension().identifier(), resolved.target());
        double visibilityRange = McPingConfig.SERVER_VISIBILITY_RANGE.get();
        double visibilityRangeSq = visibilityRange * visibilityRange;
        boolean teamOnly = McPingConfig.TEAM_ONLY.get();

        for (ServerPlayer other : level.players()) {
            if (other == sender || ((!teamOnly || sender.isAlliedTo(other))
                    && other.position().distanceToSqr(origin) <= visibilityRangeSq)) {
                PingNetwork.CHANNEL.send(outbound, PacketDistributor.PLAYER.with(other));
            }
        }
    }
}
