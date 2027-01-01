package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;

/**
 * Old {@code DetCord}, {@code ExplosiveCharge} and the nuke charge they share the class with.
 *
 * <ul>
 *   <li>{@link Kind#CORD}: cheap chain fuse, vanilla 1.5-power blast;</li>
 *   <li>{@link Kind#CHARGE}: radius-15 crater blast (old {@code ExplosionNT(15)});</li>
 *   <li>{@link Kind#NUKE}: the missile warhead (old {@code EntityNukeExplosionMK5} +
 *       {@code EntityNukeTorex} at {@code BombConfig.missileRadius}).</li>
 * </ul>
 *
 * <p>All three fire on a redstone pulse or through the detonator. The old chain reaction (a
 * {@code EntityTNTPrimedBase} spawned when another blast destroys the block) is not ported yet;
 * the blast itself still destroys neighbouring charges.</p>
 */
public class ExplosiveChargeBlock extends Block implements IBomb {

    public enum Kind {
        CORD,
        CHARGE,
        NUKE
    }

    private final Kind kind;

    public ExplosiveChargeBlock(Kind kind) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(0.1F, 0.0F)
            .sound(SoundType.METAL));
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        explode(level, pos);
    }

    /** Old {@code BlockDetonatable}: caught in another explosion, the charge goes off too. */
    @Override
    @SuppressWarnings("deprecation")
    public void wasExploded(Level level, BlockPos pos, net.minecraft.world.level.Explosion explosion) {
        if (level instanceof ServerLevel server) {
            org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.after(server, 1,
                () -> explode(server, pos));
        }
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.removeBlock(pos, false);
        switch (kind) {
            case CORD -> level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, 1.5F, Level.ExplosionInteraction.TNT);
            case CHARGE -> {
                if (level instanceof ServerLevel server) {
                    ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec
                        .builder(ExplosionType.STANDARD)
                        .radius(15.0F)
                        .radiation(0.0F)
                        .entityDamage(0.0D)
                        .build());
                }
            }
            case NUKE -> {
                if (level instanceof ServerLevel server) {
                    int radius = NuclearConfig.missileRadius;
                    ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec
                        .builder(ExplosionType.NUKE)
                        .radius(radius)
                        .radiation(radius * 10.0F)
                        .entityDamage(12.5D)
                        .build());
                }
            }
        }
        return BombReturnCode.DETONATED;
    }
}
