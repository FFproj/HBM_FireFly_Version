package com.fireflytech.core.api.recipe;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * One client-visible output icon/label for the recipe-selection panel. Holds an item stack or a
 * fluid stack (never both); the panel decides how to render it.
 */
public record OutputHint(@Nullable ItemStack item, @Nullable FluidStack fluid) {

    public OutputHint {
        item = item == null || item.isEmpty() ? null : item.copy();
        fluid = fluid == null || fluid.isEmpty() ? null : fluid.copy();
        if (item != null) fluid = null;
    }

    public static OutputHint item(ItemStack stack) {
        return new OutputHint(stack, null);
    }

    public static OutputHint fluid(FluidStack stack) {
        return new OutputHint(null, stack);
    }

    public boolean isEmpty() {
        return item == null && fluid == null;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(item != null);
        if (item != null) buf.writeItem(item);
        buf.writeBoolean(fluid != null);
        if (fluid != null) buf.writeFluidStack(fluid);
    }

    public static OutputHint read(FriendlyByteBuf buf) {
        ItemStack item = buf.readBoolean() ? buf.readItem() : null;
        FluidStack fluid = buf.readBoolean() ? buf.readFluidStack() : null;
        return new OutputHint(item, fluid);
    }
}
