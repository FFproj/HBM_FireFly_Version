package org.ffp.hbm1201machine.common.reactor.icf;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Old {@code ItemICFPellet}: two fuel types, muon flag and the depletion counters in NBT. */
public class IcfPelletItem extends Item {

    public static final long DEPLETION_BASE = 50_000_000_000L;
    public static final long DIFFICULTY_BASE = 10_000_000L;

    public IcfPelletItem() {
        super(properties());
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    public static ItemStack setup(ItemStack stack, IcfFuel first, IcfFuel second, boolean muon) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putByte("type1", (byte) first.ordinal());
        tag.putByte("type2", (byte) second.ordinal());
        tag.putBoolean("muon", muon);
        tag.putLong("depletion", 0L);
        return stack;
    }

    public static IcfFuel first(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? IcfFuel.DEUTERIUM : IcfFuel.byOrdinal(tag.getByte("type1"));
    }

    public static IcfFuel second(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? IcfFuel.TRITIUM : IcfFuel.byOrdinal(tag.getByte("type2"));
    }

    public static boolean muon(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("muon");
    }

    public static long depletion(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0L : tag.getLong("depletion");
    }

    public static long maxDepletion(ItemStack stack) {
        double value = DEPLETION_BASE / first(stack).depletionSpeed()
            / second(stack).depletionSpeed();
        return (long) value;
    }

    public static long difficulty(ItemStack stack) {
        double value = DIFFICULTY_BASE * first(stack).difficulty() * second(stack).difficulty();
        if (muon(stack)) value /= 4.0D;
        return (long) value;
    }

    /** Old {@code react}: increases depletion and returns the heat gain. */
    public static long react(ItemStack stack, long laser) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putLong("depletion", tag.getLong("depletion") + laser);
        double value = laser * first(stack).reaction() * second(stack).reaction();
        return (long) value;
    }

    public static int color(ItemStack stack) {
        IcfFuel one = first(stack);
        IcfFuel two = second(stack);
        int r = (((one.color() & 0xFF0000) >> 16) + ((two.color() & 0xFF0000) >> 16)) / 2;
        int g = (((one.color() & 0x00FF00) >> 8) + ((two.color() & 0x00FF00) >> 8)) / 2;
        int b = ((one.color() & 0x0000FF) + (two.color() & 0x0000FF)) / 2;
        return r << 16 | g << 8 | b;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal(first(stack).name() + " / " + second(stack).name()
            + (muon(stack) ? " (muon)" : "")).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(String.format(java.util.Locale.US,
            "Depletion: %,d / %,d", depletion(stack), maxDepletion(stack)))
            .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(String.format(java.util.Locale.US,
            "Laser required: %,d", difficulty(stack))).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
