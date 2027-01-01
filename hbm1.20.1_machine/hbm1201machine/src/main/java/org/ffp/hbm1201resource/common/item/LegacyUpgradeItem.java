package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Ported legacy machine upgrade; recognised by the core {@code MachineUpgrades} scanner. */
public class LegacyUpgradeItem extends LegacyItem
    implements com.fireflytech.core.api.machine.UpgradeItem {

    private final String type;
    private final int tier;

    public LegacyUpgradeItem(Properties properties, String id, String type, int tier) {
        super(properties, id);
        this.type = type;
        this.tier = tier;
    }

    public String upgradeType() {
        return type;
    }

    public int tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201resource.upgrade.type", type).withStyle(ChatFormatting.GRAY));
        if (tier > 0) tooltip.add(Component.translatable("tooltip.hbm1201resource.upgrade.tier", tier).withStyle(ChatFormatting.GRAY));
    }
}
