package com.fireflytech.core.api.machine;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;

/**
 * Declarative per-face connection rules for a machine (分析/243).
 *
 * <p>This is the static boundary the machine author declares: which faces may expose which Forge
 * capability. A face that does not connect returns <em>no</em> capability, so pipes and cables do
 * not attach and render no joint. Runtime player configuration ({@code MachineFaceConfig}, P2b)
 * can only narrow this further.
 *
 * <p>{@code null} faces (unsided/internal capability queries) always connect, so behaviour code
 * and machines that do not care about faces keep working.
 */
public final class MachineFaceSpec {

    /** Every face connects every capability (the default). */
    public static final MachineFaceSpec ALL = builder().build();

    private final Map<MachineCapability, EnumSet<Direction>> allowed;

    private MachineFaceSpec(Map<MachineCapability, EnumSet<Direction>> allowed) {
        this.allowed = allowed;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** True when {@code capability} may be exposed on {@code face}; {@code null} means internal. */
    public boolean connects(@Nullable Direction face, MachineCapability capability) {
        if (face == null) return true;
        Objects.requireNonNull(capability, "capability");
        EnumSet<Direction> faces = allowed.get(capability);
        return faces != null && faces.contains(face);
    }

    public static final class Builder {

        private final Map<MachineCapability, EnumSet<Direction>> allowed =
            new EnumMap<>(MachineCapability.class);

        private Builder() {
            for (MachineCapability capability : MachineCapability.values()) {
                allowed.put(capability, EnumSet.allOf(Direction.class));
            }
        }

        /** Disable these capabilities on one face, e.g. {@code deny(DOWN, ENERGY, FLUID)}. */
        public Builder deny(Direction face, MachineCapability... capabilities) {
            Objects.requireNonNull(face, "face");
            for (MachineCapability capability : capabilities) {
                allowed.get(Objects.requireNonNull(capability, "capability")).remove(face);
            }
            return this;
        }

        /** Disable one capability on several faces. */
        public Builder deny(MachineCapability capability, Direction... faces) {
            Objects.requireNonNull(capability, "capability");
            EnumSet<Direction> set = allowed.get(capability);
            for (Direction face : faces) set.remove(Objects.requireNonNull(face, "face"));
            return this;
        }

        /** Allow-list: the capability connects only on the given faces. */
        public Builder only(MachineCapability capability, Direction... faces) {
            Objects.requireNonNull(capability, "capability");
            EnumSet<Direction> set = EnumSet.noneOf(Direction.class);
            for (Direction face : faces) set.add(Objects.requireNonNull(face, "face"));
            allowed.put(capability, set);
            return this;
        }

        public MachineFaceSpec build() {
            Map<MachineCapability, EnumSet<Direction>> copy =
                new EnumMap<>(MachineCapability.class);
            for (Map.Entry<MachineCapability, EnumSet<Direction>> entry : allowed.entrySet()) {
                EnumSet<Direction> faces = EnumSet.noneOf(Direction.class);
                faces.addAll(entry.getValue());
                copy.put(entry.getKey(), faces);
            }
            return new MachineFaceSpec(copy);
        }
    }
}
