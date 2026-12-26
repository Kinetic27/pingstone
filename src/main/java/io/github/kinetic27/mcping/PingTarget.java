package io.github.kinetic27.mcping;

import java.util.UUID;
import net.minecraft.resources.Identifier;

public sealed interface PingTarget {
    PingTarget NONE = new None();

    record None() implements PingTarget {}

    record Block(Identifier id) implements PingTarget {}

    record TrackedEntity(int id, UUID uuid, Identifier type) implements PingTarget {
        public TrackedEntity {
            if (id < 0) {
                throw new IllegalArgumentException("Negative ping entity ID: " + id);
            }
        }
    }
}
