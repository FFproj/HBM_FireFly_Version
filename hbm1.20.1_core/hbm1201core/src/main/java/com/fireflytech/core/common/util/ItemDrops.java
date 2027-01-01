package com.fireflytech.core.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;

/**
 * Drops every stack of an item handler at a block position (分析/242 §1.4). Shared by machine
 * blocks and addon prototypes whose inventories would otherwise be voided when broken.
 */
public final class ItemDrops {

    private ItemDrops() {
    }

    public static void dropAll(Level level, BlockPos pos, IItemHandler handler) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.extractItem(slot, Integer.MAX_VALUE, false);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5,
                    pos.getZ() + 0.5, stack);
            }
        }
    }
}
