package io.github.kinetic27.mcping.client;

import io.github.kinetic27.mcping.McPingConfig;
import io.github.kinetic27.mcping.PingType;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/** A screen-local draft. Nothing touches the live config until Save. */
final class PingPreferences {
    int size, opacity, durationMs, wheelSize;
    boolean labels, smart, track, far, selfSound;
    double volume;
    final EnumMap<PingType, Integer> effects = new EnumMap<>(PingType.class);
    final List<PingType> layout = new ArrayList<>();

    PingPreferences() {
        display(false);
        sound(false);
        wheel(false);
    }

    void display(boolean defaults) {
        size = read(McPingConfig.MARKER_SIZE, defaults);
        opacity = read(McPingConfig.OPACITY, defaults);
        durationMs = read(McPingConfig.DURATION_MS, defaults);
        labels = read(McPingConfig.SHOW_LABELS, defaults);
        smart = read(McPingConfig.SMART_INFO, defaults);
        track = read(McPingConfig.TRACK_ENTITIES, defaults);
        far = read(McPingConfig.LONG_DISTANCE_VISIBILITY, defaults);
    }

    void sound(boolean defaults) {
        volume = read(McPingConfig.PING_VOLUME, defaults);
        selfSound = read(McPingConfig.SELF_SOUND, defaults);
        McPingConfig.EFFECT_VOLUME.forEach((type, setting) -> effects.put(type, read(setting, defaults)));
    }

    void wheel(boolean defaults) {
        wheelSize = read(McPingConfig.WHEEL_SIZE, defaults);
        layout.clear();
        McPingConfig.WHEEL.forEach(slot -> layout.add(read(slot, defaults)));
    }

    private static <T> T read(ConfigValue<T> setting, boolean defaults) {
        return defaults ? setting.getDefault() : setting.get();
    }

    MarkerStyle style() {
        return new MarkerStyle(size, opacity, durationMs, labels, smart, track, far);
    }

    void save() {
        McPingConfig.MARKER_SIZE.set(size);
        McPingConfig.OPACITY.set(opacity);
        McPingConfig.DURATION_MS.set(durationMs);
        McPingConfig.SHOW_LABELS.set(labels);
        McPingConfig.SMART_INFO.set(smart);
        McPingConfig.TRACK_ENTITIES.set(track);
        McPingConfig.LONG_DISTANCE_VISIBILITY.set(far);
        McPingConfig.WHEEL_SIZE.set(wheelSize);
        McPingConfig.PING_VOLUME.set(volume);
        McPingConfig.SELF_SOUND.set(selfSound);
        McPingConfig.EFFECT_VOLUME.forEach((type, setting) -> setting.set(effects.get(type)));
        for (int i = 0; i < layout.size(); i++) {
            McPingConfig.WHEEL.get(i).set(layout.get(i));
        }
        McPingConfig.CLIENT_SPEC.save();
    }
}
