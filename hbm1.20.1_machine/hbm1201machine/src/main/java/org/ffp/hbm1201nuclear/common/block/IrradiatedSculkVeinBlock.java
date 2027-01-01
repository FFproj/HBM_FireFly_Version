package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.world.level.block.SculkVeinBlock;

/**
 * Radioactive sculk vein. Extending vanilla {@link SculkVeinBlock} (rather than just
 * {@code MultifaceBlock}) keeps the waterlogged property, the six-face state, the thin-plane
 * shape, and the vanilla sculk spreader that points back at this block instance.
 */
public class IrradiatedSculkVeinBlock extends SculkVeinBlock {

    public IrradiatedSculkVeinBlock(Properties properties) {
        super(properties);
    }
}
