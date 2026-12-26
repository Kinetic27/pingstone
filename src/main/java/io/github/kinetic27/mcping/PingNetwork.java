package io.github.kinetic27.mcping;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.SimpleChannel;

public final class PingNetwork {
    // The default Forge handshake requires this channel and an exact version match on both sides.
    public static final SimpleChannel CHANNEL = ChannelBuilder
        .named(Identifier.fromNamespaceAndPath(McPingMod.MODID, "main"))
        .networkProtocolVersion(4)
        .simpleChannel();

    private PingNetwork() {
    }

    static void register() {
        CHANNEL.play().serverbound()
            .addMain(ServerboundPingSnapshot.class, ServerboundPingSnapshot.CODEC.cast(), ServerboundPingSnapshot::handle)
            .addMain(ServerboundPingRequest.class, StreamCodec.ofMember(ServerboundPingRequest::encode, ServerboundPingRequest::decode),
                ServerboundPingRequest::handle)
            .addMain(PingRules.Request.class, StreamCodec.ofMember(PingRules.Request::encode, PingRules.Request::decode),
                PingRules.Request::handle);
        CHANNEL.play().clientbound()
            .addMain(ClientboundPingEvent.class, StreamCodec.ofMember(ClientboundPingEvent::encode, ClientboundPingEvent::decode),
                ClientboundPingEvent::handle)
            .addMain(PingRules.Reply.class, StreamCodec.ofMember(PingRules.Reply::encode, PingRules.Reply::decode),
                PingRules.Reply::handle);
        CHANNEL.build();
    }
}
