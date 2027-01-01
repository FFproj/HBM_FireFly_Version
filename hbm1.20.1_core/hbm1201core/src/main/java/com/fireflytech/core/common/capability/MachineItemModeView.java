package com.fireflytech.core.common.capability;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Item handler view restricted to insert and/or extract (分析/243 P2b).
 *
 * <p>Backs the runtime per-face {@link com.fireflytech.core.api.machine.MachineIoMode} for ITEM:
 * {@code IN} keeps only {@link #insertItem}, {@code OUT} keeps only {@link #extractItem}. Lives in
 * core so both the single-block machine path ({@code AbstractMachineBlockEntity}) and the
 * multiblock port-cell path ({@code PartCapabilityProvider}) can hand out the same view.
 */
public final class MachineItemModeView implements IItemHandler {

    private final IItemHandler delegate;
    private final boolean insert;
    private final boolean extract;

    public MachineItemModeView(IItemHandler delegate, boolean insert, boolean extract) {
        this.delegate = delegate;
        this.insert = insert;
        this.extract = extract;
    }

    @Override
    public int getSlots() {
        return delegate.getSlots();
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return delegate.getStackInSlot(slot);
    }

    @Override
    public int getSlotLimit(int slot) {
        return delegate.getSlotLimit(slot);
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        return insert ? delegate.insertItem(slot, stack, simulate) : stack;
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        return extract ? delegate.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return insert && delegate.isItemValid(slot, stack);
    }
}
