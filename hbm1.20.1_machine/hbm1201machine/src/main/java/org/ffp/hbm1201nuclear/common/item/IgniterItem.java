package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code igniter}: the prototype warhead's dedicated firing handle. The prototype block is
 * not ported yet, so the item is a real, obtainable component with its old tooltip; the
 * prototype port will accept it through the block's own {@code use} hook.
 */
public class IgniterItem extends Item {

    public IgniterItem() {
        super(properties());
    }

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201nuclear.igniter.tooltip"));
    }
}
