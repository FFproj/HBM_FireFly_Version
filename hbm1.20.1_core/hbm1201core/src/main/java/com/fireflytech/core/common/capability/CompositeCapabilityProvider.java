package com.fireflytech.core.common.capability;

import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Dispatches to a fixed list of providers in order. Block entities hold one of these instead of
 * implementing capability routing themselves (code-structure spec §7.2).
 */
public final class CompositeCapabilityProvider implements ICapabilityProvider {

    private final ICapabilityProvider[] providers;

    public CompositeCapabilityProvider(ICapabilityProvider... providers) {
        this.providers = providers.clone();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        for (ICapabilityProvider provider : providers) {
            LazyOptional<T> optional = provider.getCapability(cap, side);
            if (optional.isPresent()) return optional;
        }
        return LazyOptional.empty();
    }
}
