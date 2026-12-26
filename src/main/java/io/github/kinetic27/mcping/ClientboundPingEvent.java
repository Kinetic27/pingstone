package io.github.kinetic27.mcping;

import io.github.kinetic27.mcping.client.McPingClient;
import io.netty.handler.codec.DecoderException;
import net.minecraft.SharedConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

public record ClientboundPingEvent(PingType type, double x, double y, double z, String senderName,
                                   Identifier dimension, PingTarget target) {
    private static final int NONE = 0;
    private static final int BLOCK = 1;
    private static final int TRACKED_ENTITY = 2;

    public static void encode(ClientboundPingEvent message, FriendlyByteBuf buffer) {
        PingType.STREAM_CODEC.encode(buffer, message.type);
        buffer.writeDouble(message.x);
        buffer.writeDouble(message.y);
        buffer.writeDouble(message.z);
        buffer.writeUtf(message.senderName, SharedConstants.MAX_PLAYER_NAME_LENGTH);
        buffer.writeIdentifier(message.dimension);
        switch (message.target) {
            case PingTarget.None ignored -> buffer.writeByte(NONE);
            case PingTarget.Block block -> {
                buffer.writeByte(BLOCK);
                buffer.writeIdentifier(block.id());
            }
            case PingTarget.TrackedEntity entity -> {
                buffer.writeByte(TRACKED_ENTITY);
                buffer.writeVarInt(entity.id());
                buffer.writeUUID(entity.uuid());
                buffer.writeIdentifier(entity.type());
            }
        }
    }

    public static ClientboundPingEvent decode(FriendlyByteBuf buffer) {
        PingType type = PingType.STREAM_CODEC.decode(buffer);
        double x = buffer.readDouble();
        double y = buffer.readDouble();
        double z = buffer.readDouble();
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new DecoderException("Non-finite ping position");
        }
        String senderName = buffer.readUtf(SharedConstants.MAX_PLAYER_NAME_LENGTH);
        Identifier dimension = buffer.readIdentifier();
        int tag = buffer.readUnsignedByte();
        PingTarget target = switch (tag) {
            case NONE -> PingTarget.NONE;
            case BLOCK -> new PingTarget.Block(buffer.readIdentifier());
            case TRACKED_ENTITY -> {
                int id = buffer.readVarInt();
                if (id < 0) {
                    throw new DecoderException("Negative ping entity ID: " + id);
                }
                yield new PingTarget.TrackedEntity(id, buffer.readUUID(), buffer.readIdentifier());
            }
            default -> throw new DecoderException("Unknown ping target tag: " + tag);
        };
        return new ClientboundPingEvent(type, x, y, z, senderName, dimension, target);
    }

    public static void handle(ClientboundPingEvent message, CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            McPingClient.handlePingEvent(message);
        }
    }
}
