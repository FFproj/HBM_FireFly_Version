package org.ffp.hbm1201resource.client.color;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.ffp.hbm1201resource.common.item.ResourceFluidContainerItem;

/** Tints the overlay layers of the ported fluid containers from the fluid's legacy color. */
public final class FluidContainerColors {

    public static int color(ItemStack stack, int tintIndex) {
        if (tintIndex == 0) return 0xFFFFFFFF;
        String id = ResourceFluidContainerItem.getFluidId(stack);
        FluidInfo info = FluidTraits.get(id);
        if (info == null) return 0xFFFFFFFF;
        Item item = stack.getItem();
        if (item == ModItems.CANISTER_FULL.get()) {
            return info.canisterColor() == -1 ? 0xFFFFFFFF : info.canisterColor();
        }
        if (item == ModItems.GAS_FULL.get()) {
            int color = tintIndex == 1 ? info.gasBottleColor() : info.gasLabelColor();
            return color == -1 ? 0xFFFFFFFF : color;
        }
        return info.color();
    }

    private FluidContainerColors() {}
}
