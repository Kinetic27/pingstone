package io.github.kinetic27.mcping;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;
import java.util.Locale;

public enum PingType {
    DANGER(0xFFFF4545),
    RESOURCE(0xFF47E5BC),
    ON_MY_WAY(0xFF5BC0DE),
    ATTACK(0xFFFFB947),
    HELP(0xFF4CC96B),
    GATHER(0xFFB283FF),
    QUESTION(0xFFF3D04A),
    MONSTER(0xFFFF872E),
    RETREAT(0xFFE06A6A),
    PUSH(0xFFFFB947),
    DEFEND(0xFFFFB947),
    BAIT(0xFFFFB947),
    GENERIC(0xFF4285F4);

    private static final List<PingType> TYPES = List.of(values());
    private static final List<PingType> DEFAULTS = TYPES.subList(0, 8);
    private static final List<PingType> CHOICES = TYPES.subList(0, GENERIC.ordinal());
    private static final double SECTOR_ANGLE = Math.TAU / DEFAULTS.size();

    static final StreamCodec<ByteBuf, PingType> STREAM_CODEC = ByteBufCodecs.idMapper(id -> {
        if (id < 0 || id >= TYPES.size()) {
            throw new DecoderException("Unknown ping type: " + id);
        }
        return TYPES.get(id);
    }, PingType::ordinal);

    private final String id;
    private final int color;

    PingType(int color) {
        this.id = name().toLowerCase(Locale.ROOT);
        this.color = color;
    }

    public int iconIndex() {
        return ordinal();
    }

    public String id() {
        return this.id;
    }

    public int color() {
        return this.color;
    }

    public static List<PingType> defaults() {
        return DEFAULTS;
    }

    public static List<PingType> choices() {
        return CHOICES;
    }

    public static int sector(double dx, double dy, double deadzoneRadius) {
        if (Math.hypot(dx, dy) <= deadzoneRadius) {
            return -1;
        }

        double clockwiseFromTop = Math.atan2(dx, -dy);
        long sector = Math.round(clockwiseFromTop / SECTOR_ANGLE);
        return Math.floorMod(sector, DEFAULTS.size());
    }

    public static PingType selected(int sector, List<PingType> layout) {
        return sector == -1 ? GENERIC : layout.get(sector);
    }
}
