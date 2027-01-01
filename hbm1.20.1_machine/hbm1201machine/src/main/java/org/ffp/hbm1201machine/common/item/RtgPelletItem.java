package org.ffp.hbm1201machine.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * RTG pellet, ported from {@code ItemRTGPellet}. The heat value feeds the radiolysis chamber
 * (heat above 100 cracks fluids, and the machine generates {@code heat × 10} FE/t).
 *
 * <p>Deviation from 1.0.27: decay into depleted pellets is not implemented yet — the pellets
 * stay at full heat. The depleted item/subtypes come with the reactor fuel batch.
 */
public class RtgPelletItem extends Item {

    private final int heat;

    public RtgPelletItem(int heat) {
        super(properties());
        this.heat = heat;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    public int heat() {
        return heat;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201nuclear.rtg_pellet.heat").append(String.valueOf(heat)));
    }
}
