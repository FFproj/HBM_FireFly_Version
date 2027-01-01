package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Fresh arc-furnace electrode; NBT {@code Durability} counts completed operations. */
public class LegacyArcElectrodeItem extends LegacyItem {

    public static final String DURABILITY_TAG = "Durability";

    private final LegacyArcElectrodeData.Info info;

    public LegacyArcElectrodeItem(Properties properties, LegacyArcElectrodeData.Info info) {
        super(properties.stacksTo(1), info.id());
        this.info = info;
    }

    public LegacyArcElectrodeData.Info info() {
        return info;
    }

    public String electrodeType() {
        return info.type();
    }

    public int maxDurability() {
        return info.maxDurability();
    }

    public String burntId() {
        return info.burntId();
    }

    public static int getDurability(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, tag.getInt(DURABILITY_TAG));
    }

    /** Increments durability; returns true when the electrode is depleted. */
    public static boolean damage(ItemStack stack, int max) {
        int next = getDurability(stack) + 1;
        stack.getOrCreateTag().putInt(DURABILITY_TAG, next);
        return next >= max;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201resource.electrode", info.type()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201resource.uses",
            getDurability(stack) + " / " + maxDurability())
            .withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getDurability(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        if (maxDurability() <= 0) return 0;
        return Math.min(13, Math.round(13.0F * getDurability(stack) / maxDurability()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFFAA00;
    }
}
