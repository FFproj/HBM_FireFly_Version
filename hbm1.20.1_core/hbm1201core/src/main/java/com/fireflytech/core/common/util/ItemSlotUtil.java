package com.fireflytech.core.common.util;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Programmatic insertion into machine "take-only" slots (coke output, filled/empty container
 * outputs). {@link ItemStackHandler#insertItem} rejects anything whose {@code isItemValid} is
 * false, which is exactly how take-only slots are declared; machines still need to place their
 * own outputs there, so this helper writes the resulting stack directly.
 */
public final class ItemSlotUtil {

    private ItemSlotUtil() {}

    public static boolean canInsert(ItemStackHandler inventory, int slot, ItemStack stack) {
        if (stack.isEmpty()) return true;
        int limit = Math.min(inventory.getSlotLimit(slot), stack.getMaxStackSize());
        ItemStack existing = inventory.getStackInSlot(slot);
        if (existing.isEmpty()) return stack.getCount() <= limit;
        if (!ItemStack.isSameItemSameTags(existing, stack)) return false;
        return existing.getCount() + stack.getCount() <= Math.min(limit, existing.getMaxStackSize());
    }

    /** Inserts {@code stack} into {@code slot}, bypassing the take-only {@code isItemValid}. */
    public static boolean insert(ItemStackHandler inventory, int slot, ItemStack stack) {
        if (!canInsert(inventory, slot, stack)) return false;
        ItemStack existing = inventory.getStackInSlot(slot);
        if (existing.isEmpty()) {
            inventory.setStackInSlot(slot, stack.copy());
        } else {
            existing.grow(stack.getCount());
            inventory.setStackInSlot(slot, existing);
        }
        return true;
    }
}
