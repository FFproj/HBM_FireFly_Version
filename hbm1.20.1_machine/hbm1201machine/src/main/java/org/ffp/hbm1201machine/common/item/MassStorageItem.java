package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.level.block.Block;
import org.ffp.hbm1201machine.common.block.MassStorageBlock;

/** Block item for one {@link MassStorageBlock.Variant}; placement writes the variant state. */
public class MassStorageItem extends MachineBlockItem {

    private final MassStorageBlock.Variant variant;

    public MassStorageItem(Block block, Properties properties, MassStorageBlock.Variant variant) {
        super(block, properties);
        this.variant = variant;
    }

    public MassStorageBlock.Variant variant() {
        return variant;
    }
}
