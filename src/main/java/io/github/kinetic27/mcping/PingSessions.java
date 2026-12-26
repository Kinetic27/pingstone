package io.github.kinetic27.mcping;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Network handlers and player lifecycle callbacks run on the logical server thread.
final class PingSessions {
    private static final int MAX_HOLD_TICKS = 200;
    private static final Map<UUID, PingSessions> SESSIONS = new HashMap<>();

    private long nextCapture;
    private long expiresAt;
    private PingRateLimit limit = new PingRateLimit();
    private AuthoritativePingSnapshot pending;

    private PingSessions() {
    }

    static void register() {
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(PingSessions::forget);
        PlayerEvent.PlayerRespawnEvent.BUS.addListener(PingSessions::cancel);
        PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener(PingSessions::cancel);
        ServerStoppedEvent.BUS.addListener(event -> SESSIONS.clear());
    }

    private static void forget(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SESSIONS.remove(player.getUUID());
        }
    }

    private static void cancel(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PingSessions session = SESSIONS.get(player.getUUID());
            if (session != null) {
                session.pending = null;
            }
        }
    }

    static void resetLimits() {
        SESSIONS.values().forEach(session -> session.limit = new PingRateLimit());
    }

    static void begin(ServerPlayer sender, Vec3 aim) {
        PingSessions session = SESSIONS.computeIfAbsent(sender.getUUID(), id -> new PingSessions());
        // A new press always invalidates the previous (possibly cancelled) selection.
        session.pending = null;
        long now = sender.level().getGameTime();
        if (!sender.isAlive() || sender.isSpectator() || now < session.nextCapture) {
            return;
        }
        // At most one raycast per player per server tick, even with both rate options off.
        session.nextCapture = now + 1;
        session.expiresAt = now + MAX_HOLD_TICKS;
        session.pending = AuthoritativePingSnapshot.capture(sender, aim);
    }

    static AuthoritativePingSnapshot.Resolved confirm(ServerPlayer sender) {
        PingSessions session = SESSIONS.get(sender.getUUID());
        if (session == null || session.pending == null) {
            return null;
        }
        AuthoritativePingSnapshot snapshot = session.pending;
        session.pending = null;
        long now = sender.level().getGameTime();
        if (!sender.isAlive() || sender.isSpectator() || now > session.expiresAt) {
            return null;
        }
        if (!session.limit.trySend(now, McPingConfig.COOLDOWN_TICKS.get(), McPingConfig.BURST_LIMIT.get())) {
            int left = session.limit.blockedTicks(now);
            if (left > 0) {
                sender.sendOverlayMessage(Component.translatable("settings.mcping.limited", (left + 19) / 20));
            }
            return null;
        }
        return snapshot.resolve(sender);
    }
}
