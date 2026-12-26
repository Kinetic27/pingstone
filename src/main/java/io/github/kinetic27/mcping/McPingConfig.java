package io.github.kinetic27.mcping;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class McPingConfig {
    private static final ForgeConfigSpec.Builder SERVER_BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder CLIENT_BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.IntValue SERVER_VISIBILITY_RANGE = SERVER_BUILDER
        .comment("Recipients must be within this many blocks of the ping, in the same dimension.")
        .defineInRange("visibilityRange", 500, PingRules.MIN_RANGE, PingRules.MAX_RANGE);

    public static final ForgeConfigSpec.BooleanValue TEAM_ONLY = SERVER_BUILDER
        .comment("Only share with members of the sender's scoreboard team. Without a team, only the sender sees it.")
        .define("teamOnly", false);

    public static final ForgeConfigSpec.IntValue COOLDOWN_TICKS = SERVER_BUILDER
        .comment("Minimum number of server ticks between pings per player (20 ticks = 1 second).")
        .defineInRange("cooldownTicks", 0, 0, PingRules.MAX_COOLDOWN);

    public static final ForgeConfigSpec.BooleanValue BURST_LIMIT = SERVER_BUILDER
        .comment("After six pings in five seconds, block further pings for five seconds.")
        .define("burstLimit", false);

    public static final ForgeConfigSpec.BooleanValue LONG_DISTANCE_VISIBILITY = CLIENT_BUILDER
        .comment("Keep world ping markers visible at long range by clamping them to the screen edge.")
        .define("longDistanceVisibility", true);

    public static final ForgeConfigSpec.DoubleValue PING_VOLUME = CLIENT_BUILDER
        .comment("Ping volume, also affected by the game's UI volume. Set to 0 to mute.")
        .defineInRange("pingVolume", 0.8D, 0.0D, 1.0D);

    public static final ForgeConfigSpec.BooleanValue SELF_SOUND = CLIENT_BUILDER.define("selfSound", true);
    public static final ForgeConfigSpec.BooleanValue SMART_INFO = CLIENT_BUILDER.define("smartInfo", true);
    public static final ForgeConfigSpec.BooleanValue TRACK_ENTITIES = CLIENT_BUILDER.define("trackEntities", true);
    public static final ForgeConfigSpec.BooleanValue SHOW_LABELS = CLIENT_BUILDER.define("showLabels", true);
    public static final int MIN_MARKER_SIZE = 60;
    public static final int MAX_MARKER_SIZE = 150;
    public static final ForgeConfigSpec.IntValue MARKER_SIZE = markerSize("markerSizePercent");
    public static final ForgeConfigSpec.IntValue INFO_TEXT_SIZE = markerSize("infoTextSizePercent");
    public static final ForgeConfigSpec.IntValue INFO_BOX_SIZE = markerSize("infoBoxSizePercent");
    public static final ForgeConfigSpec.IntValue OPACITY = CLIENT_BUILDER.defineInRange("markerOpacityPercent", 100, 20, 100);
    public static final ForgeConfigSpec.IntValue DURATION_MS = CLIENT_BUILDER.defineInRange("markerDurationMs", 3400, 1000, 10000);
    public static final ForgeConfigSpec.IntValue WHEEL_SIZE = CLIENT_BUILDER.defineInRange("wheelSizePercent", 100, 75, 150);
    public static final List<ForgeConfigSpec.EnumValue<PingType>> WHEEL = wheelSlots();
    public static final Map<PingType, ForgeConfigSpec.IntValue> EFFECT_VOLUME = effectVolumes();

    public static final ForgeConfigSpec SERVER_SPEC = SERVER_BUILDER.build();
    public static final ForgeConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();

    private McPingConfig() {
    }

    private static ForgeConfigSpec.IntValue markerSize(String key) {
        return CLIENT_BUILDER.defineInRange(key, 100, MIN_MARKER_SIZE, MAX_MARKER_SIZE);
    }

    private static List<ForgeConfigSpec.EnumValue<PingType>> wheelSlots() {
        String[] slots = {"up", "upRight", "right", "downRight", "down", "downLeft", "left", "upLeft"};
        var values = new ArrayList<ForgeConfigSpec.EnumValue<PingType>>();
        for (int i = 0; i < slots.length; i++) {
            values.add(CLIENT_BUILDER.defineEnum("wheel." + slots[i], PingType.defaults().get(i), PingType.choices()));
        }
        return List.copyOf(values);
    }

    private static Map<PingType, ForgeConfigSpec.IntValue> effectVolumes() {
        var volumes = new EnumMap<PingType, ForgeConfigSpec.IntValue>(PingType.class);
        for (PingType type : PingType.values()) {
            volumes.put(type, CLIENT_BUILDER.defineInRange("effectVolumePercent." + type.id(), 100, 0, 100));
        }
        return Map.copyOf(volumes);
    }
}
