package com.fireflytech.core.common.capability;

import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Dedicated capability provider exposing an {@link IFluidHandler} as the native
 * {@link ForgeCapabilities#FLUID_HANDLER} capability. Kept separate from the block entity
 * per code-structure spec §7.2, mirroring {@code EnergyStorageProvider}.
 *
 * <p>The sided constructor hands out a per-face handler (see
 * {@code api.fluid.SidedFluidHandler}); the plain constructor exposes one handler for all faces.
 * Sided optionals are cached per face and rebuilt after {@link #invalidate()}, so a face/filter
 * change can invalidate what third-party pipes are holding without permanently losing the cap.
 */
public final class FluidStorageProvider implements ICapabilityProvider {

    @Nullable
    private final IFluidHandler storage;
    @Nullable
    private final Function<Direction, IFluidHandler> sided;
    private LazyOptional<IFluidHandler> fluidOptional = LazyOptional.empty();
    private final Map<Direction, LazyOptional<IFluidHandler>> sidedOptionals = new HashMap<>();

    public FluidStorageProvider(IFluidHandler storage) {
        this.storage = storage;
        this.sided = null;
    }

    public FluidStorageProvider(Function<Direction, IFluidHandler> sided) {
        this.storage = null;
        this.sided = sided;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap != ForgeCapabilities.FLUID_HANDLER) return LazyOptional.empty();
        if (sided != null) {
            IFluidHandler handler = sided.apply(side);
            if (handler == null) return LazyOptional.empty();
            return sidedOptionals.computeIfAbsent(side, key -> LazyOptional.of(() -> handler)).cast();
        }
        if (!fluidOptional.isPresent()) fluidOptional = LazyOptional.of(() -> storage);
        return fluidOptional.cast();
    }

    public void invalidate() {
        fluidOptional.invalidate();
        fluidOptional = LazyOptional.empty();
        sidedOptionals.values().forEach(LazyOptional::invalidate);
        sidedOptionals.clear();
    }
}
