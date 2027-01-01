package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Depleted/melted electrode; cannot be reused, replace it. */
public class LegacyBurntElectrodeItem extends LegacyItem {

    private final LegacyArcElectrodeData.Info info;

    public LegacyBurntElectrodeItem(Properties properties, LegacyArcElectrodeData.Info info) {
        super(properties.stacksTo(1), info.burntId());
        this.info = info;
    }

    public LegacyArcElectrodeData.Info info() {
        return info;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201resource.electrode.molten").withStyle(ChatFormatting.DARK_RED));
    }
}
