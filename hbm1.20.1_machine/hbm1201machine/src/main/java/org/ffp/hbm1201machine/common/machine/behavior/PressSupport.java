package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.recipe.PressRecipe;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import org.ffp.hbm1201resource.common.item.StampType;
import org.jetbrains.annotations.Nullable;

/**
 * Shared slot/recipe helpers for the press family. The three machines have different state
 * machines but identical slots 1/2/3 (stamp, input, output) and recipe lookup.
 */
final class PressSupport {

    static final int STAMP_SLOT = 1;
    static final int INPUT_SLOT = 2;
    static final int OUTPUT_SLOT = 3;

    private PressSupport() {}

    @Nullable
    static StampType stampType(ItemStackHandler inventory) {
        ItemStack stamp = inventory.getStackInSlot(STAMP_SLOT);
        return stamp.getItem() instanceof LegacyStampItem item ? item.stampType() : null;
    }

    @Nullable
    static PressRecipe recipeFor(Level level, ItemStackHandler inventory) {
        StampType type = stampType(inventory);
        if (type == null) return null;
        return PressRecipe.find(level, inventory.getStackInSlot(INPUT_SLOT), type);
    }

    /** Output slot 3 must be empty or hold the same result with room. */
    static boolean canOutput(ItemStackHandler inventory, ItemStack result) {
        if (result.isEmpty()) return false;
        ItemStack out = inventory.getStackInSlot(OUTPUT_SLOT);
        if (out.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(out, result)) return false;
        return out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    static void addOutput(ItemStackHandler inventory, ItemStack result) {
        ItemStack out = inventory.getStackInSlot(OUTPUT_SLOT);
        if (out.isEmpty()) {
            inventory.setStackInSlot(OUTPUT_SLOT, result.copy());
        } else {
            out.grow(result.getCount());
            inventory.setStackInSlot(OUTPUT_SLOT, out);
        }
    }

    /** Wear the stamp once; clears the slot when it breaks. */
    static void wearStamp(ItemStackHandler inventory) {
        ItemStack stamp = inventory.getStackInSlot(STAMP_SLOT);
        if (stamp.isEmpty()) return;
        if (LegacyStampItem.wear(stamp)) {
            inventory.setStackInSlot(STAMP_SLOT, ItemStack.EMPTY);
        } else {
            inventory.setStackInSlot(STAMP_SLOT, stamp);
        }
    }
}
