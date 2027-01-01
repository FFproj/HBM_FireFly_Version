package com.fireflytech.core.common.capability;

import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Dedicated capability provider for an {@link IItemHandler} (N1 machine inventories), mirroring
 * {@link EnergyStorageProvider} and {@link FluidStorageProvider}.
 *
 * <p>Sided optionals are cached per face and rebuilt after {@link #invalidate()}.
 */
public final class ItemHandlerProvider implements ICapabilityProvider {

    @Nullable
    private final IItemHandler storage;
    @Nullable
    private final Function<Direction, IItemHandler> sided;
    private LazyOptional<IItemHandler> itemOptional = LazyOptional.empty();
    private final Map<Direction, LazyOptional<IItemHandler>> sidedOptionals = new HashMap<>();

    public ItemHandlerProvider(IItemHandler handler) {
        this.storage = handler;
        this.sided = null;
    }

    public ItemHandlerProvider(Function<Direction, IItemHandler> sided) {
        this.storage = null;
        this.sided = sided;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap != ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
        if (sided != null) {
            IItemHandler handler = sided.apply(side);
            if (handler == null) return LazyOptional.empty();
            return sidedOptionals.computeIfAbsent(side, key -> LazyOptional.of(() -> handler)).cast();
        }
        if (!itemOptional.isPresent()) itemOptional = LazyOptional.of(() -> storage);
        return itemOptional.cast();
    }

    public void invalidate() {
        itemOptional.invalidate();
        itemOptional = LazyOptional.empty();
        sidedOptionals.values().forEach(LazyOptional::invalidate);
        sidedOptionals.clear();
    }
}
