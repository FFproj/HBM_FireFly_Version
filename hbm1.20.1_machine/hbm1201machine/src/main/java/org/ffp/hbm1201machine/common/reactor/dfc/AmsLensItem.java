package org.ffp.hbm1201machine.common.reactor.dfc;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Old {@code ItemLens}: a 432,000,000-point focusing lens for the DFC stabilizer. */
public class AmsLensItem extends Item {

    public static final long MAX_DAMAGE = 60L * 60L * 60L * 20L * 100L;
    private static final String DAMAGE_TAG = "lensDamage";

    public AmsLensItem() {
        super(properties());
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    public static long damage(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0L : tag.getLong(DAMAGE_TAG);
    }

    public static void setDamage(ItemStack stack, long value) {
        stack.getOrCreateTag().putLong(DAMAGE_TAG, Math.max(0L, value));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return damage(stack) > 0L;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        double remaining = (double) (MAX_DAMAGE - damage(stack)) / MAX_DAMAGE;
        return (int) Math.round(remaining * 13.0D);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x00AAFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        long remaining = MAX_DAMAGE - damage(stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.US,
            "Durability: %,d / %,d (%.0f%%)", remaining, MAX_DAMAGE,
            remaining * 100.0D / MAX_DAMAGE)).withStyle(ChatFormatting.AQUA));
    }
}
