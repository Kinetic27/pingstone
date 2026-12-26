package io.github.kinetic27.mcping.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.kinetic27.mcping.ClientboundPingEvent;
import io.github.kinetic27.mcping.McPingConfig;
import io.github.kinetic27.mcping.McPingMod;
import io.github.kinetic27.mcping.PingNetwork;
import io.github.kinetic27.mcping.PingRules;
import io.github.kinetic27.mcping.PingType;
import io.github.kinetic27.mcping.ServerboundPingRequest;
import io.github.kinetic27.mcping.ServerboundPingSnapshot;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3fc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;

public final class McPingClient {
    private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath(McPingMod.MODID, "controls")
    );
    private static final KeyMapping ACTIVATE_KEY = new KeyMapping(
        "key.mcping.open_wheel", KeyConflictContext.IN_GAME, KeyModifier.NONE,
        InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, KEY_CATEGORY, 0
    );
    private static final KeyMapping SETTINGS_KEY = new KeyMapping(
        "key.mcping.settings", KeyConflictContext.IN_GAME, KeyModifier.NONE,
        InputConstants.Type.KEYBOARD, InputConstants.KEY_F9, KEY_CATEGORY, 0
    );
    private static final int MAX_MARKERS = 12;
    private static final Deque<Marker> MARKERS = new ArrayDeque<>();
    private static long nextSoundAt;

    private McPingClient() {
    }

    public static void register(FMLJavaModLoadingContext context) {
        ConfigScreenHandler.ConfigScreenFactory.register(context, PingSettingsScreen::new);
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            event.register(ACTIVATE_KEY);
            event.register(SETTINGS_KEY);
        });
        AddGuiOverlayLayersEvent.BUS.addListener(McPingClient::onAddGuiOverlayLayers);
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> reset());
        ClientPlayerNetworkEvent.Clone.BUS.addListener(event -> reset());
        // Open on the actual press so that a tap entirely between ticks still has a matching release.
        InputEvent.Key.BUS.addListener(event -> {
            if (event.getAction() == InputConstants.PRESS) {
                onPress(InputConstants.getKey(event.getInfo()));
            }
        });
        InputEvent.MouseButton.Post.BUS.addListener(event -> {
            if (event.getAction() == InputConstants.PRESS) {
                onPress(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
            }
        });
    }

    private static void reset() {
        MARKERS.clear();
        nextSoundAt = 0;
    }

    private static void onPress(InputConstants.Key key) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() != null || minecraft.gui.overlay() != null || !minecraft.isWindowActive()
                || minecraft.level == null || minecraft.player == null || !minecraft.player.isAlive()) {
            return;
        }
        if (SETTINGS_KEY.isActiveAndMatches(key)) {
            minecraft.gui.setScreen(new PingSettingsScreen(null));
            return;
        }
        if (!ACTIVATE_KEY.isActiveAndMatches(key) || minecraft.player.isSpectator()) {
            return;
        }
        // Apply pre-press motion before the screen releases the cursor.
        minecraft.mouseHandler.handleAccumulatedMovement();
        var aim = new ServerboundPingSnapshot(minecraft.player.getYRot(), minecraft.player.getXRot());
        PingWheelScreen wheel = new PingWheelScreen();
        minecraft.gui.setScreen(wheel);
        if (minecraft.gui.screen() == wheel) {
            PingNetwork.CHANNEL.send(aim, PacketDistributor.SERVER.noArg());
        }
    }

    static boolean matchesActivationRelease(KeyEvent event) {
        return ACTIVATE_KEY.matches(event);
    }

    static boolean matchesActivationRelease(MouseButtonEvent event) {
        return ACTIVATE_KEY.matchesMouse(event);
    }

    static void submitPing(PingType type) {
        PingNetwork.CHANNEL.send(new ServerboundPingRequest(type), PacketDistributor.SERVER.noArg());
    }

    public static void handleRules(PingRules.Reply reply) {
        if (Minecraft.getInstance().gui.screen() instanceof PingSettingsScreen screen) {
            screen.receiveRules(reply);
        }
    }

    static void playSound(PingType type, float volume, Vec3 position, boolean preview) {
        if (volume <= 0) {
            return;
        }
        Identifier sound = Identifier.fromNamespaceAndPath(McPingMod.MODID, "ping." + type.id());
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.UI, volume, 1.0F,
            SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE,
            position.x, position.y, position.z, preview));
    }

    public static void handlePingEvent(ClientboundPingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || !minecraft.level.dimension().identifier().equals(event.dimension())) {
            return;
        }

        long now = Util.getMillis();
        Vec3 origin = new Vec3(event.x(), event.y(), event.z());
        float volume = McPingConfig.PING_VOLUME.get().floatValue() * McPingConfig.EFFECT_VOLUME.get(event.type()).get() / 100.0F;
        boolean own = event.senderName().equals(minecraft.player.getGameProfile().name());
        if (volume > 0 && now >= nextSoundAt && (!own || McPingConfig.SELF_SOUND.get())) {
            playSound(event.type(), volume, origin, false);
            nextSoundAt = now + 100;
        }

        MARKERS.removeIf(marker -> marker.origin.distanceToSqr(origin) < 0.25);
        if (MARKERS.size() >= MAX_MARKERS) {
            MARKERS.removeFirst();
        }
        MARKERS.addLast(new Marker(event.type(), event.senderName(), origin, new SmartTarget(event.target(), origin), now));
    }

    private static void onAddGuiOverlayLayers(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().addAbove(
            ForgeLayeredDraw.POST_SLEEP_STACK,
            Identifier.fromNamespaceAndPath(McPingMod.MODID, "world_ping_overlay"),
            ForgeLayeredDraw.SUBTITLE_OVERLAY,
            McPingClient::renderWorldMarkers
        );
    }

    private static void renderWorldMarkers(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        long now = Util.getMillis();
        if (MARKERS.isEmpty()) {
            return;
        }
        MarkerStyle style = MarkerStyle.current();
        while (!MARKERS.isEmpty() && now - MARKERS.getFirst().createdAt >= style.durationMs()) {
            MARKERS.removeFirst();
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (MARKERS.isEmpty() || minecraft.level == null || minecraft.player == null) {
            return;
        }

        Camera camera = minecraft.gameRenderer.mainCamera();
        Vec3 eye = minecraft.player.getEyePosition();
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        var labels = new ArrayList<ScreenRectangle>(MARKERS.size());
        for (Marker marker : MARKERS) {
            Vec3 position = marker.target.position(minecraft.player, partialTick, style.track());
            Vec3 relative = position.subtract(camera.position());
            MarkerProjection projected = MarkerProjection.project(
                -dot(relative, camera.leftVector()), dot(relative, camera.upVector()), dot(relative, camera.forwardVector()),
                camera.getFov(), graphics.guiWidth(), graphics.guiHeight(), style.far(), eye.distanceTo(position));
            if (projected != null) {
                long age = now - marker.createdAt;
                PingVisuals.renderWorldMarker(graphics, minecraft.font, projected, marker.type, marker.sender, marker.target, style, age, labels);
            }
        }
    }

    private static double dot(Vec3 v, Vector3fc axis) {
        return v.x * axis.x() + v.y * axis.y() + v.z * axis.z();
    }

    private record Marker(PingType type, String sender, Vec3 origin, SmartTarget target, long createdAt) {
    }
}
