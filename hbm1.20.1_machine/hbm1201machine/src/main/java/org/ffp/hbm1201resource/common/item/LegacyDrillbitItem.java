package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Ported legacy drillbit with the old speed/tier/fortune/vein/silk stats. */
public class LegacyDrillbitItem extends LegacyItem {

    private final double speed;
    private final int tier;
    private final int fortune;
    private final boolean vein;
    private final boolean silk;

    public LegacyDrillbitItem(Properties properties, String id, double speed, int tier,
                              int fortune, boolean vein, boolean silk) {
        super(properties, id);
        this.speed = speed;
        this.tier = tier;
        this.fortune = fortune;
        this.vein = vein;
        this.silk = silk;
    }

    public double drillSpeed() {
        return speed;
    }

    public int drillTier() {
        return tier;
    }

    public int fortune() {
        return fortune;
    }

    public boolean veinMiner() {
        return vein;
    }

    public boolean silkTouch() {
        return silk;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201resource.drillbit.speed",
            (int) (speed * 100) + "%").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.hbm1201resource.drillbit.tier", tier).withStyle(ChatFormatting.YELLOW));
        if (fortune > 0) tooltip.add(Component.translatable("tooltip.hbm1201resource.drillbit.fortune", fortune).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (vein) tooltip.add(Component.translatable("tooltip.hbm1201resource.drillbit.vein").withStyle(ChatFormatting.GREEN));
        if (silk) tooltip.add(Component.translatable("tooltip.hbm1201resource.drillbit.silk").withStyle(ChatFormatting.GREEN));
    }
}
