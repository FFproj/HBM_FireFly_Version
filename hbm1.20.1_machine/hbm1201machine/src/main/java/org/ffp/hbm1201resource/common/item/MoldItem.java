package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** One casting mold item (old {@code ItemMold} subtypes became separate item ids). */
public class MoldItem extends Item {

    private final Mold mold;

    public MoldItem(Properties properties, Mold mold) {
        super(properties);
        this.mold = mold;
    }

    public Mold mold() {
        return mold;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable(mold.titleKey()).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("mold.hbm1201resource.fits")
            .withStyle(mold.large() ? ChatFormatting.RED : ChatFormatting.GOLD));
        tooltip.add(Component.translatable("mold.hbm1201resource.cost", mold.cost())
            .withStyle(ChatFormatting.GRAY));
    }
}
