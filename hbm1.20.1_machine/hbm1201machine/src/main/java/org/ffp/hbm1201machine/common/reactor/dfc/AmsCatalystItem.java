package org.ffp.hbm1201machine.common.reactor.dfc;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemCatalyst}: the DFC core needs one in each side slot to colour and enable the
 * reaction. The power/heat/fuel modifiers were carried by the old item but unused by the 1.0.27
 * core; they are kept for the AMS machines that are still missing.
 */
public class AmsCatalystItem extends Item {

    private final int color;
    private final long powerAbs;
    private final float powerMod;
    private final float heatMod;
    private final float fuelMod;

    public AmsCatalystItem(int color) {
        this(color, 0L, 1.0F, 1.0F, 1.0F);
    }

    public AmsCatalystItem(int color, long powerAbs, float powerMod, float heatMod, float fuelMod) {
        super(properties());
        this.color = color;
        this.powerAbs = powerAbs;
        this.powerMod = powerMod;
        this.heatMod = heatMod;
        this.fuelMod = fuelMod;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    public int color() {
        return color;
    }

    public long powerAbs() {
        return powerAbs;
    }

    public float powerMod() {
        return powerMod;
    }

    public float heatMod() {
        return heatMod;
    }

    public float fuelMod() {
        return fuelMod;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm1201machine.ams_catalyst.spice")
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.ams_catalyst.colors")
            .withStyle(ChatFormatting.DARK_AQUA));
    }
}
