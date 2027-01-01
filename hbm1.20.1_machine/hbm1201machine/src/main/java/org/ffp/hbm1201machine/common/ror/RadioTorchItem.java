package org.ffp.hbm1201machine.common.ror;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/**
 * Block item for RTTY torches. It tries to place before the support block handles the click, so
 * a torch can be attached directly to an RBMK column/chest/machine whose GUI would otherwise
 * consume the right-click. If placement is not possible, the click falls through to the block.
 */
public class RadioTorchItem extends BlockItem {

    public RadioTorchItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        InteractionResult result = useOn(context);
        return result.consumesAction() ? result : InteractionResult.PASS;
    }
}
