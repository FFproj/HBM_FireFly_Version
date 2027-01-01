package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Community edition {@code residue} ("Cloud Residue").
 *
 * <p>The community jar has no class or texture for this block, so the port keeps the visible
 * effect it describes: a soft cloud leftover that slowly fades back to air. It drops nothing and
 * is purely cosmetic.</p>
 */
public class ResidueBlock extends Block {

    public ResidueBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_LIGHT_GRAY)
            .strength(0.5F, 0.0F)
            .sound(SoundType.SNOW)
            .noOcclusion()
            .noLootTable()
            .randomTicks());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(50) == 0) {
            level.removeBlock(pos, false);
        }
    }
}
