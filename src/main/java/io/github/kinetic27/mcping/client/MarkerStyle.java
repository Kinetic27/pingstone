package io.github.kinetic27.mcping.client;

import io.github.kinetic27.mcping.McPingConfig;

record MarkerStyle(int size, int textSize, int boxSize, int opacity, int durationMs,
                   boolean labels, boolean smart, boolean track, boolean far) {
    static MarkerStyle current() {
        return new MarkerStyle(McPingConfig.MARKER_SIZE.get(), McPingConfig.INFO_TEXT_SIZE.get(), McPingConfig.INFO_BOX_SIZE.get(),
            McPingConfig.OPACITY.get(), McPingConfig.DURATION_MS.get(),
            McPingConfig.SHOW_LABELS.get(), McPingConfig.SMART_INFO.get(), McPingConfig.TRACK_ENTITIES.get(),
            McPingConfig.LONG_DISTANCE_VISIBILITY.get());
    }

    float alpha(long age) {
        return opacity / 100.0F * Math.clamp((durationMs - age) / 600.0F, 0.0F, 1.0F);
    }
}
