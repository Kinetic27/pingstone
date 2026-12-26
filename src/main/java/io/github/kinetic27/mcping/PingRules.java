package io.github.kinetic27.mcping;

import io.github.kinetic27.mcping.client.McPingClient;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.Optional;

/** Settings are read and written on the logical server, including for LAN worlds. */
public record PingRules(int range, boolean teamOnly, int cooldownTicks, boolean burstLimit) {
    public static final int MIN_RANGE = 16;
    public static final int MAX_RANGE = 4096;
    public static final int MAX_COOLDOWN = 200;

    public PingRules {
        if (range < MIN_RANGE || range > MAX_RANGE || cooldownTicks < 0 || cooldownTicks > MAX_COOLDOWN) {
            throw new DecoderException("Invalid Pingstone server settings");
        }
    }

    private static PingRules current() {
        return new PingRules(McPingConfig.SERVER_VISIBILITY_RANGE.get(), McPingConfig.TEAM_ONLY.get(),
            McPingConfig.COOLDOWN_TICKS.get(), McPingConfig.BURST_LIMIT.get());
    }

    private void save() {
        if (cooldownTicks != McPingConfig.COOLDOWN_TICKS.get() || burstLimit != McPingConfig.BURST_LIMIT.get()) {
            PingSessions.resetLimits();
        }
        McPingConfig.SERVER_VISIBILITY_RANGE.set(range);
        McPingConfig.TEAM_ONLY.set(teamOnly);
        McPingConfig.COOLDOWN_TICKS.set(cooldownTicks);
        McPingConfig.BURST_LIMIT.set(burstLimit);
        McPingConfig.SERVER_SPEC.save();
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(range);
        buffer.writeBoolean(teamOnly);
        buffer.writeVarInt(cooldownTicks);
        buffer.writeBoolean(burstLimit);
    }

    private static PingRules read(FriendlyByteBuf buffer) {
        return new PingRules(buffer.readVarInt(), buffer.readBoolean(), buffer.readVarInt(), buffer.readBoolean());
    }

    public record Request(Optional<PingRules> update) {
        void encode(FriendlyByteBuf buffer) {
            buffer.writeBoolean(update.isPresent());
            update.ifPresent(rules -> rules.write(buffer));
        }

        static Request decode(FriendlyByteBuf buffer) {
            return new Request(buffer.readBoolean() ? Optional.of(read(buffer)) : Optional.empty());
        }

        void handle(CustomPayloadEvent.Context context) {
            var sender = context.getSender();
            if (sender == null || !McPingConfig.SERVER_SPEC.isLoaded()) {
                return;
            }
            var server = sender.level().getServer();
            boolean owner = server.isSingleplayerOwner(sender.nameAndId())
                || sender.permissions().hasPermission(Permissions.COMMANDS_OWNER);
            if (update.isEmpty()) {
                PingNetwork.CHANNEL.send(new Reply(current(), owner), PacketDistributor.PLAYER.with(sender));
            } else if (owner) {
                update.get().save();
                sender.sendOverlayMessage(Component.translatable("settings.mcping.saved"));
            } else {
                sender.sendOverlayMessage(Component.translatable("settings.mcping.denied"));
            }
        }
    }

    public record Reply(PingRules rules, boolean editable) {
        void encode(FriendlyByteBuf buffer) {
            rules.write(buffer);
            buffer.writeBoolean(editable);
        }

        static Reply decode(FriendlyByteBuf buffer) {
            return new Reply(read(buffer), buffer.readBoolean());
        }

        void handle(CustomPayloadEvent.Context context) {
            McPingClient.handleRules(this);
        }
    }
}
