package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModItems;

/**
 * Old {@code ModItems.particle_*}: every particle capsule returns an empty capsule when consumed.
 * The accelerator source hands the empty back to its container slots; the detector requires empty
 * capsules in its container slots before it can package the output.
 */
public class PaParticleItem extends Item {

    public PaParticleItem() {
        super(properties());
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return new ItemStack(ModItems.PARTICLE_EMPTY.get());
    }
}
