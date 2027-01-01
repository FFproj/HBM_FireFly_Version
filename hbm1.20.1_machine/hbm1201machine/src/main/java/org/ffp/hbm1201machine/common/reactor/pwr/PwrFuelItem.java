package org.ffp.hbm1201machine.common.reactor.pwr;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * One PWR fuel stack. The old mod used one meta item for fresh/hot/depleted fuel; the port uses
 * one item id per fuel and stage (the RBMK pellet convention).
 */
public class PwrFuelItem extends Item {

    public enum Stage {
        FRESH,
        HOT,
        DEPLETED
    }

    private final PwrFuel fuel;
    private final Stage stage;

    public PwrFuelItem(PwrFuel fuel, Stage stage) {
        super(properties());
        this.fuel = fuel;
        this.stage = stage;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties();
    }

    public PwrFuel fuel() {
        return fuel;
    }

    public Stage stage() {
        return stage;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (stage == Stage.FRESH) {
            tooltip.add(Component.literal("Heat per flux: " + fuel.heatEmission() + " TU")
                .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("Reaction function: "
                + (fuel.id().toUpperCase(Locale.ROOT))).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.hbm1201machine.legacy")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
