package com.fireflytech.core.api.fluid;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;

/**
 * Reusable per-face fluid I/O configuration for machines. Stores a world-facing {@link
 * FluidSideMode} per direction (default BOTH), persists it as {@code side_<name>}, and resolves
 * the handler for a face or for an old-HBM port cell (which may expose two directions).
 *
 * <p>Handlers are supplied by the behaviour: {@code input} may be {@code null} for output-only
 * machines, {@code output} may be {@code null} for input-only machines, and {@code both} should be
 * the composite most appropriate for a fully open face.
 */
public final class FluidPortConfig {

    private final EnumMap<Direction, FluidSideMode> sides = new EnumMap<>(Direction.class);
    /** Faces the player (or an old save) actually configured; unset faces derive a default. */
    private final EnumMap<Direction, Boolean> explicit = new EnumMap<>(Direction.class);

    public FluidPortConfig() {
        for (Direction side : Direction.values()) {
            sides.put(side, FluidSideMode.BOTH);
            explicit.put(side, false);
        }
    }

    /** Stored mode. Unset faces report BOTH until {@link #effectiveMode} derives one. */
    public FluidSideMode mode(Direction side) {
        return sides.getOrDefault(side, FluidSideMode.BOTH);
    }

    /** True when this face was set by the player or came from an old save's {@code side_*} key. */
    public boolean isExplicit(Direction side) {
        return explicit.getOrDefault(side, false);
    }

    public void set(Direction side, @Nullable FluidSideMode mode) {
        sides.put(side, mode == null ? FluidSideMode.BOTH : mode);
        explicit.put(side, true);
    }

    public FluidSideMode cycle(Direction side) {
        FluidSideMode next = mode(side).cycle();
        set(side, next);
        return next;
    }

    /**
     * Mode actually used for a face: the stored value when explicit, otherwise the role-derived
     * default (single-direction port: fill-only → INPUT, drain-only → OUTPUT). Legacy composite
     * handlers carry no structural role, so they keep the historical BOTH default.
     */
    public FluidSideMode effectiveMode(Direction side, @Nullable IFluidHandler input,
                                       @Nullable IFluidHandler output, IFluidHandler both) {
        if (isExplicit(side)) return mode(side);
        if (!FluidHandlers.isRoleKnown(both)) return mode(side);
        boolean fill = FluidHandlers.canFill(both) || FluidHandlers.canFill(input);
        boolean drain = FluidHandlers.canDrain(both) || FluidHandlers.canDrain(output);
        if (fill && drain) return FluidSideMode.BOTH;
        if (fill) return FluidSideMode.INPUT;
        if (drain) return FluidSideMode.OUTPUT;
        return FluidSideMode.NONE;
    }

    /** Persist only faces the player explicitly configured (分析/209 §4.3). */
    public void save(CompoundTag tag) {
        for (Direction side : Direction.values()) {
            if (!isExplicit(side)) continue;
            tag.putString("side_" + side.getSerializedName(), mode(side).name());
        }
    }

    /** Old saves wrote every face; any present {@code side_*} key is treated as explicit. */
    public void load(CompoundTag tag) {
        for (Direction side : Direction.values()) {
            String key = "side_" + side.getSerializedName();
            if (!tag.contains(key)) continue;
            try {
                sides.put(side, FluidSideMode.valueOf(tag.getString(key)));
            } catch (IllegalArgumentException ignored) {
                sides.put(side, FluidSideMode.BOTH);
            }
            explicit.put(side, true);
        }
    }

    /** Handler for one world face; {@code null} for NONE (or a mode whose handler is absent). */
    @Nullable
    public IFluidHandler view(@Nullable Direction side, @Nullable IFluidHandler input,
                              @Nullable IFluidHandler output, IFluidHandler both) {
        if (side == null) return both;
        return narrow(effectiveMode(side, input, output, both), input, output, both);
    }

    /**
     * Handler for an old-HBM port cell. A specific face query must belong to one of the port's
     * world directions; an unsided query (HBM net terminal) combines every direction of the port,
     * so a corner is input-only only when all of its faces are input.
     */
    @Nullable
    public IFluidHandler viewForPorts(@Nullable List<Direction> worldDirs, @Nullable Direction side,
                                      @Nullable IFluidHandler input, @Nullable IFluidHandler output,
                                      IFluidHandler both) {
        if (worldDirs == null || worldDirs.isEmpty()) return view(side, input, output, both);
        if (side != null) {
            return worldDirs.contains(side) ? view(side, input, output, both) : null;
        }
        boolean multi = worldDirs.size() > 1;
        boolean anyInput = false;
        boolean anyOutput = false;
        for (Direction direction : worldDirs) {
            // A multi-direction port keeps the old HBM "port group" default; only single-direction
            // ports derive from the handler role (§5.2).
            FluidSideMode mode = !isExplicit(direction) && multi
                ? mode(direction)
                : effectiveMode(direction, input, output, both);
            anyInput |= mode.canFill();
            anyOutput |= mode.canDrain();
        }
        if (!anyInput && !anyOutput) return null;
        if (anyInput && anyOutput) return narrow(FluidSideMode.BOTH, input, output, both);
        return narrow(anyInput ? FluidSideMode.INPUT : FluidSideMode.OUTPUT, input, output, both);
    }

    /**
     * Network role for an old-HBM port cell (分析/212). Mirrors {@link #viewForPorts}: the role is
     * derived from the configured modes, not from probing the composite handler, so an input port
     * can never be discovered as a provider.
     */
    public FluidPortRole roleForPorts(@Nullable List<Direction> worldDirs, @Nullable Direction side,
                                      @Nullable IFluidHandler input, @Nullable IFluidHandler output,
                                      IFluidHandler both) {
        if (worldDirs == null || worldDirs.isEmpty()) {
            return FluidHandlers.roleOf(viewForPorts(worldDirs, side, input, output, both));
        }
        if (side != null) {
            if (!worldDirs.contains(side)) return FluidPortRole.UNSPECIFIED;
            return roleOf(effectiveMode(side, input, output, both));
        }
        boolean multi = worldDirs.size() > 1;
        boolean anyFill = false;
        boolean anyDrain = false;
        for (Direction direction : worldDirs) {
            FluidSideMode mode = !isExplicit(direction) && multi
                ? mode(direction)
                : effectiveMode(direction, input, output, both);
            anyFill |= mode.canFill();
            anyDrain |= mode.canDrain();
        }
        if (anyFill && anyDrain) return FluidPortRole.BOTH;
        if (anyFill) return FluidPortRole.INPUT;
        if (anyDrain) return FluidPortRole.OUTPUT;
        return FluidPortRole.UNSPECIFIED;
    }

    private static FluidPortRole roleOf(FluidSideMode mode) {
        return switch (mode) {
            case INPUT -> FluidPortRole.INPUT;
            case OUTPUT -> FluidPortRole.OUTPUT;
            case BOTH -> FluidPortRole.BOTH;
            case NONE -> FluidPortRole.UNSPECIFIED;
        };
    }

    /**
     * Role safety (I4): a face may only expose an operation its handler structurally supports.
     * Unknown composites are returned as-is so legacy behaviour is unchanged.
     */
    @Nullable
    private static IFluidHandler narrow(FluidSideMode mode, @Nullable IFluidHandler input,
                                        @Nullable IFluidHandler output, IFluidHandler both) {
        IFluidHandler candidate = switch (mode) {
            case NONE -> null;
            case INPUT -> input;
            case OUTPUT -> output;
            case BOTH -> both;
        };
        if (candidate == null || !FluidHandlers.isRoleKnown(candidate)) return candidate;
        return switch (mode) {
            case INPUT -> FluidHandlers.canFill(candidate) ? candidate : null;
            case OUTPUT -> FluidHandlers.canDrain(candidate) ? candidate : null;
            case BOTH -> FluidHandlers.canFill(candidate) || FluidHandlers.canDrain(candidate)
                ? candidate : null;
            case NONE -> null;
        };
    }
}
