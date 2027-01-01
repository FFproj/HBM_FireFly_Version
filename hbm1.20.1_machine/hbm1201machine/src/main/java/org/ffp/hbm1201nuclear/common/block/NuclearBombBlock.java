package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;

/**
 * Placeable nuclear bomb. Right-click detonates it in place: the block is consumed, then the
 * nuclear module's {@code ExplosionEngine} runs the paced Balefire column/ring crater (every
 * nuclear blast uses the same destruction logic) and deposits the fallout field.
 * Power and radiation yield are tunable constants for the first version.
 */
public class NuclearBombBlock extends Block {

    /** Blast radius in blocks. */
    public static final float RADIUS = 15.0f;

    /** Radiation yield deposited as fallout over the blast radius. */
    public static final float RADIATION = 1000.0f;

    public NuclearBombBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f).sound(SoundType.METAL));
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);

        level.removeBlock(pos, false);
        ExplosionEngine.detonateScheduled(level, pos, ExplosionSpec.builder(ExplosionType.NUKE)
            .radius(RADIUS)
            .radiation(RADIATION)
            .build());
        return InteractionResult.CONSUME;
    }
}
