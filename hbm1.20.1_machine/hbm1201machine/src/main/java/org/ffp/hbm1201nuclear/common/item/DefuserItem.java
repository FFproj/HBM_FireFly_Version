package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemDefuser}: right-click a landmine to disarm it safely and pick it back up.
 *
 * <p>The old item was a durability tool; the durability is not modelled yet, so both the regular
 * and the desh version are endless. The desh version is accepted by the same check.</p>
 */
public class DefuserItem extends Item {

    public DefuserItem() {
        super(properties());
    }

    /** Extracted so the super() argument holds no inline new (devmonitor verifier trap). */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201nuclear.defuser.tooltip")
            .withStyle(ChatFormatting.GRAY));
    }
}
