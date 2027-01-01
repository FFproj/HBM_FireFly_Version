package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler;

/**
 * Old {@code BombFlameWar}: a saturation barrage.
 *
 * <p>The old block ran 150 radius-4 blasts scattered over 51×11×51 blocks and then a radius-15
 * blast at the centre. The port feeds the same numbers into the explosion engine and spreads the
 * small ones over a couple of seconds so a single tick does not carry the whole barrage.</p>
 */
public class FlameWarBlock extends Block implements IBomb {

    private static final int SCATTER = 150;

    public FlameWarBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        explode(level, pos);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.removeBlock(pos, false);
        if (!(level instanceof ServerLevel server)) return BombReturnCode.DETONATED;

        server.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
            SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 1.0F);

        ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec
            .builder(ExplosionType.STANDARD)
            .radius(15.0F)
            .entityDamage(200.0D)
            .build());

        for (int i = 0; i < SCATTER; i++) {
            int dx = server.random.nextInt(51) - 25;
            int dy = server.random.nextInt(11) - 5;
            int dz = server.random.nextInt(51) - 25;
            BlockPos target = pos.offset(dx, dy, dz);
            int delay = 1 + server.random.nextInt(40);
            MultiBombScheduler.after(server, delay, () -> ExplosionEngine.detonateScheduled(
                server, target, ExplosionSpec.builder(ExplosionType.STANDARD)
                    .radius(4.0F)
                    .entityDamage(25.0D)
                    .build()));
        }
        return BombReturnCode.DETONATED;
    }
}
