package org.ffp.hbm1201machine.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Tooltip lines for the fuel/oxidizer input slots: the loaded missile decides which fluid the
 * tank accepts, so the slot itself shows the requirement instead of only the tank gauge.
 */
final class LaunchSlotTooltips {

    private LaunchSlotTooltips() {
    }

    static List<Component> forSlot(@Nullable Fluid fluid, boolean liquidFueled,
                                   boolean hasMissile, boolean oxidizer) {
        List<Component> lines = new ArrayList<>(2);
        lines.add(Component.translatable(oxidizer
            ? "tooltip.hbm1201machine.launch.oxidizer_slot"
            : "tooltip.hbm1201machine.launch.fuel_slot"));
        if (fluid != null) {
            lines.add(Component.translatable("tooltip.hbm1201machine.launch.requires",
                new FluidStack(fluid, 1).getDisplayName()));
        } else if (!hasMissile) {
            lines.add(Component.translatable(
                "tooltip.hbm1201machine.launch.insert_missile"));
        } else if (!liquidFueled) {
            lines.add(Component.translatable(
                "tooltip.hbm1201machine.launch.solid_no_liquid"));
        } else {
            lines.add(Component.translatable("tooltip.hbm1201machine.launch.no_type"));
        }
        return lines;
    }

    /** One extra line for the tank gauge: its current type, or the "load a missile" hint. */
    static Component typeLine(@Nullable Fluid fluid) {
        if (fluid == null) {
            return Component.translatable("tooltip.hbm1201machine.launch.no_type");
        }
        return Component.translatable("tooltip.hbm1201machine.launch.requires",
            new FluidStack(fluid, 1).getDisplayName());
    }
}
