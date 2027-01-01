package org.ffp.hbm1201machine.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.satellite.ISatChip;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemSatChip}: an item that stores a satellite frequency in NBT ({@code freq}). The
 * satellite items themselves are also {@code ItemSatChip} instances in 1.0.27; this class is the
 * base for the plain ID-chip and can be reused for satellite items.
 */
public class SatChipItem extends Item implements ISatChip {

    public SatChipItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("satchip.frequency").append(": " + getFreq(stack)));
        if (this == ModItems.SAT_FOEQ.get()) {
            tooltip.add(Component.translatable("satchip.foeq"));
        }
        if (this == ModItems.SAT_GERALD.get()) {
            for (String line : Component.translatable("satchip.gerald.desc").getString().split("\\$")) {
                tooltip.add(Component.literal(line));
            }
        }
        if (this == ModItems.SAT_LASER.get()) {
            tooltip.add(Component.translatable("satchip.laser"));
        }
        if (this == ModItems.SAT_MAPPER.get()) {
            tooltip.add(Component.translatable("satchip.mapper"));
        }
        if (this == ModItems.SAT_MINER.get()) {
            tooltip.add(Component.translatable("satchip.miner"));
        }
        if (this == ModItems.SAT_LUNAR_MINER.get()) {
            tooltip.add(Component.translatable("satchip.lunar_miner"));
        }
        if (this == ModItems.SAT_RADAR.get()) {
            tooltip.add(Component.translatable("satchip.radar"));
        }
        if (this == ModItems.SAT_RESONATOR.get()) {
            tooltip.add(Component.translatable("satchip.resonator"));
        }
        if (this == ModItems.SAT_SCANNER.get()) {
            tooltip.add(Component.translatable("satchip.scanner"));
        }
    }
}
