package org.ffp.hbm1201machine.common.reactor.watz;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Old {@code ItemWatzPellet}: the yield is stored in NBT and decreases while burning. */
public class WatzPelletItem extends Item {

    private static final String YIELD_TAG = "watzYield";

    private final WatzPelletType type;
    private final boolean depleted;

    public WatzPelletItem(WatzPelletType type, boolean depleted) {
        super(properties(depleted));
        this.type = type;
        this.depleted = depleted;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties(boolean depleted) {
        return new Item.Properties().stacksTo(depleted ? 64 : 16);
    }

    public WatzPelletType type() {
        return type;
    }

    public boolean depleted() {
        return depleted;
    }

    public static double storedYield(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(YIELD_TAG)) return WatzPelletType.YIELD;
        return tag.getDouble(YIELD_TAG);
    }

    public static void setStoredYield(ItemStack stack, double value) {
        stack.getOrCreateTag().putDouble(YIELD_TAG, value);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (depleted) {
            tooltip.add(Component.literal("Depleted").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.literal(String.format(java.util.Locale.US,
            "Yield: %,.0f / %,.0f", storedYield(stack), WatzPelletType.YIELD))
            .withStyle(ChatFormatting.GOLD));
    }
}
