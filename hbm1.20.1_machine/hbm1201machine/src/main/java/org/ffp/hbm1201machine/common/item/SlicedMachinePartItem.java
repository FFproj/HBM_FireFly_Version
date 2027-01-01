package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Block item for auto-placed slice shells. It deliberately cannot be placed: a manually placed
 * part has no master/offset, and would become a full-cube "ghost" rendering the origin slice.
 * Legitimate parts are only created by {@code SliceMultiblock.place} via {@code setBlock}.
 */
public final class SlicedMachinePartItem extends BlockItem {

    public SlicedMachinePartItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    @Override
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        return null; // no placement context -> the item is not consumed/placed
    }
}
