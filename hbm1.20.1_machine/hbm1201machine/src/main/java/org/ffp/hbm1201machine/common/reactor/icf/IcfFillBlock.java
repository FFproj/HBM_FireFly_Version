package org.ffp.hbm1201machine.common.reactor.icf;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Old dummyable fill: the solid 17x7x5 body of the assembled ICF core. Unbreakable so the chamber
 * can only be dismantled through the core block, which restores the hollow shell.
 */
public class IcfFillBlock extends Block {

    public IcfFillBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(-1.0F, 3_600_000.0F));
    }
}
