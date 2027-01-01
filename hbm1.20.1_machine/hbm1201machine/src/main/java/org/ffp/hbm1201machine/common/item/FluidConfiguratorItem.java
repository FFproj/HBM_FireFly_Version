package org.ffp.hbm1201machine.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Side configurator for fluid machines/tanks: right-click a machine face to cycle
 * NONE → INPUT → OUTPUT → BOTH. The old mod used the screwdriver for several settings; this item
 * is the modern-mod style per-side config tool.
 */
public class FluidConfiguratorItem extends Item {

    public FluidConfiguratorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201machine.fluid_configurator.1"));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.fluid_configurator.2"));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.fluid_configurator.3")
            .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
