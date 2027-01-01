package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * ZIRNOX fuel / breeding rod, ported from {@code ItemZirnoxRod}.
 *
 * <p>Usage is stored as the old {@code life} integer in NBT and shown through the durability bar,
 * with {@code maxLife} as the denominator. Depleted and breeding-product rods have
 * {@code maxLife = 0} and never show a bar.</p>
 */
public class ZirnoxRodItem extends Item {

    public static final String NBT_LIFE = "life";

    private final int maxLife;
    private final int heat;
    private final boolean breeding;
    private final boolean depleted;

    public ZirnoxRodItem(Properties properties, int maxLife, int heat, boolean breeding, boolean depleted) {
        super(properties);
        this.maxLife = maxLife;
        this.heat = heat;
        this.breeding = breeding;
        this.depleted = depleted;
    }

    public int maxLife() {
        return maxLife;
    }

    public int heat() {
        return heat;
    }

    public boolean breeding() {
        return breeding;
    }

    public boolean depleted() {
        return depleted;
    }

    // ------------------------------------------------------------------ life

    public static int life(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getInt(NBT_LIFE) : 0;
    }

    public static void setLife(ItemStack stack, int life) {
        stack.getOrCreateTag().putInt(NBT_LIFE, Math.max(life, 0));
    }

    public static int incrementLife(ItemStack stack) {
        int next = life(stack) + 1;
        setLife(stack, next);
        return next;
    }

    /** 0 = fresh, 1 = spent; 0 for items without a life counter. */
    public static float depletion(ItemStack stack) {
        if (!(stack.getItem() instanceof ZirnoxRodItem rod) || rod.maxLife <= 0) return 0.0F;
        return Mth.clamp((float) life(stack) / (float) rod.maxLife, 0.0F, 1.0F);
    }

    public static boolean isSpent(ItemStack stack) {
        return stack.getItem() instanceof ZirnoxRodItem rod && rod.getLifeLeft(stack) <= 0;
    }

    public int getLifeLeft(ItemStack stack) {
        return maxLife <= 0 ? 0 : Math.max(maxLife - life(stack), 0);
    }

    // ------------------------------------------------------------------ display

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return maxLife > 0 && life(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        if (maxLife <= 0) return 0;
        return Math.round(13.0F * depletion(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float depletion = depletion(stack);
        return Mth.hsvToRgb((1.0F - depletion) * 0.33F, 0.9F, 0.9F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (maxLife > 0) {
            tooltip.add(Component.translatable("tooltip.hbm1201nuclear.zirnox.depletion",
                String.format("%.3f", depletion(stack) * 100.0F)).withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.translatable("tooltip.hbm1201nuclear.zirnox.heat", heat)
                .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.hbm1201nuclear.zirnox.life", maxLife)
                .withStyle(ChatFormatting.GRAY));
        }
        if (breeding) {
            tooltip.add(Component.translatable("tooltip.hbm1201nuclear.zirnox.breeding")
                .withStyle(ChatFormatting.GREEN));
        }
    }
}
