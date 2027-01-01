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
 * Old {@code ItemAMSCore}: a DFC reactor core. Old {@code TileEntityCore.getCore()} only used the
 * item identity (500/650/800/2500), while powerBase/heatBase/fuelBase are carried for the AMS
 * machines that are still missing. Stack size is 1 like the old item.
 */
public class AmsCoreItem extends Item {

    private final int multiplier;
    private final long powerBase;
    private final int heatBase;
    private final int fuelBase;

    public AmsCoreItem(int multiplier, long powerBase, int heatBase, int fuelBase) {
        super(properties());
        this.multiplier = multiplier;
        this.powerBase = powerBase;
        this.heatBase = heatBase;
        this.fuelBase = fuelBase;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    public int multiplier() {
        return multiplier;
    }

    public long powerBase() {
        return powerBase;
    }

    public int heatBase() {
        return heatBase;
    }

    public int fuelBase() {
        return fuelBase;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm1201machine.ams_core.multiplier", multiplier)
            .withStyle(ChatFormatting.AQUA));
        if (this == org.ffp.hbm1201machine.common.init.ModItems.AMS_CORES.get("thingy").get()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.ams_core.thingy")
                .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}
