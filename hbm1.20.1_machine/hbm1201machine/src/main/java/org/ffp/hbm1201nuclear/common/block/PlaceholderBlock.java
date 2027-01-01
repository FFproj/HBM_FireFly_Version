package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * A creative-tab placeholder for an old nuke-tab block that has not been ported yet.
 *
 * <p>The community edition's nuke tab has ~36 blocks that this port does not implement (Gadget,
 * Fat Man, Ivy Mike, Fleija, Solinium, Prototype, N45, custom nuke, mines, det cord, barrels,
 * …). They are registered with their own ids, textures and names so the tab shows the complete
 * old line-up; right-clicking does nothing until the real block is ported.</p>
 */
public class PlaceholderBlock extends Block {

    public PlaceholderBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 6000.0F)
            .sound(SoundType.METAL));
    }
}
