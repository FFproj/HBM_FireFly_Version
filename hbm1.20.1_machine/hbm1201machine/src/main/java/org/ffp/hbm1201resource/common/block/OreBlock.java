package org.ffp.hbm1201resource.common.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Generic ported legacy ore block (special outgas/scorched behaviors are added later). */
public class OreBlock extends Block {

    private final String legacyId;

    public OreBlock(BlockBehaviour.Properties properties, String legacyId) {
        super(properties);
        this.legacyId = legacyId;
    }

    public String legacyId() {
        return legacyId;
    }
}
