package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Legacy single-fluid cell (UF6, deuterium, ...): consuming it in crafting returns an empty cell. */
public class LegacyCellItem extends LegacyItem {

    @Nullable
    private final Supplier<? extends net.minecraft.world.item.Item> emptyItem;

    public LegacyCellItem(Properties properties, String id, @Nullable Supplier<? extends net.minecraft.world.item.Item> emptyItem) {
        super(properties, id);
        this.emptyItem = emptyItem;
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return emptyItem != null;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return emptyItem == null ? ItemStack.EMPTY : new ItemStack(emptyItem.get());
    }
}
