package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.common.radiation.RadiationSavedData;
import org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler;
import org.ffp.hbm1201nuclear.common.bomb.ThermoEffects;
import org.ffp.hbm1201nuclear.common.explosion.WasteConversion;

/**
 * Old {@code RedBarrel} / {@code YellowBarrel}: the nuke-tab barrels.
 *
 * <ul>
 *   <li>red/pink: 2.5-power fiery blast;</li>
 *   <li>lox: 1-power blast + the freezer;</li>
 *   <li>taint: 1-power blast (the taint block itself is not ported);</li>
 *   <li>yellow: 12-power blast, waste radius 35 and a chunk radiation spike;</li>
 *   <li>vitrified: same blast, but only a slow ambient dose.</li>
 * </ul>
 *
 * <p>Like the old {@code BlockDetonatable}: a barrel that is caught in another explosion
 * detonates after a short fuse, and one that touches fire goes off immediately. Yellow/vitrified
 * barrels tick radiation into their chunk every second.</p>
 */
public class BarrelBlock extends Block implements IBomb {

    public enum Style {
        RED, PINK, YELLOW, VITRIFIED, LOX, TAINT
    }

    private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    private final Style style;

    public BarrelBlock(Style style) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(0.5F, 2.5F)
            .sound(SoundType.METAL)
            .noOcclusion());
        this.style = style;
        registerDefaultState(stateDefinition.any());
    }

    public Style style() {
        return style;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return SHAPE;
    }

    /** Old {@code BlockDetonatable.onNeighborBlockChange}: touching fire sets the barrel off. */
    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) return;
        if (level.getBlockState(fromPos).is(Blocks.FIRE)
            || level.getBlockState(pos.above()).is(Blocks.FIRE)) {
            explode(level, pos);
        }
    }

    /** Old {@code onBlockDestroyedByExplosion}: prime with a fuse instead of vanishing. */
    @Override
    @SuppressWarnings("deprecation")
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level.isClientSide) return;
        if (!(level instanceof ServerLevel server)) return;
        int fuse = level.random.nextInt(100) + 50;
        Style primed = this.style;
        MultiBombScheduler.after(server, fuse, () -> blast(server, pos, primed));
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.removeBlock(pos, false);
        if (level instanceof ServerLevel server) {
            blast(server, pos, this.style);
        }
        return BombReturnCode.DETONATED;
    }

    private static void blast(ServerLevel level, BlockPos pos, Style style) {
        switch (style) {
            case RED, PINK -> ExplosionEngine.detonateScheduled(level, pos,
                ExplosionSpec.builder(ExplosionType.STANDARD)
                    .radius(2.5F)
                    .crater(true)
                    .fire(true)
                    .build());
            case LOX -> {
                ExplosionEngine.detonateScheduled(level, pos,
                    ExplosionSpec.builder(ExplosionType.STANDARD)
                        .radius(1.0F)
                        .crater(true)
                        .fire(false)
                        .build());
                ThermoEffects.freezer(level, pos, 7);
            }
            case TAINT -> {
                ExplosionEngine.detonateScheduled(level, pos,
                    ExplosionSpec.builder(ExplosionType.STANDARD)
                        .radius(1.0F)
                        .crater(true)
                        .fire(false)
                        .build());
                // Old behaviour: 100 rolls in a 9^3 box turn solid blocks into taint 4-6.
                for (int i = 0; i < 100; i++) {
                    BlockPos target = pos.offset(level.random.nextInt(9) - 4,
                        level.random.nextInt(9) - 4, level.random.nextInt(9) - 4);
                    if (!level.hasChunkAt(target)) continue;
                    BlockState state = level.getBlockState(target);
                    if (state.isAir() || !state.isSolidRender(level, target)) continue;
                    if (state.is(org.ffp.hbm1201nuclear.common.init.ModBlocks.TAINT.get())) {
                        continue;
                    }
                    level.setBlock(target, org.ffp.hbm1201nuclear.common.init.ModBlocks.TAINT
                        .get().defaultBlockState().setValue(
                            org.ffp.hbm1201nuclear.common.block.TaintBlock.LEVEL,
                            level.random.nextInt(3) + 4), 2);
                }
            }
            case YELLOW, VITRIFIED -> {
                // Old: one in three leaves the green ooze behind instead of a crater.
                if (level.random.nextInt(3) == 0) {
                    level.setBlock(pos, org.ffp.hbm1201nuclear.common.init.ModBlocks.TOXIC_BLOCK
                        .get().defaultBlockState(), 2);
                } else {
                    ExplosionEngine.detonateScheduled(level, pos,
                        ExplosionSpec.builder(ExplosionType.STANDARD)
                            .radius(12.0F)
                            .crater(true)
                            .fire(true)
                            .build());
                }
                WasteConversion.waste(level, pos, 35);
                for (int i = -5; i <= 5; i++) {
                    for (int j = -5; j <= 5; j++) {
                        for (int k = -5; k <= 5; k++) {
                            if (level.random.nextInt(5) != 0) continue;
                            BlockPos gas = pos.offset(i, j, k);
                            if (!level.hasChunkAt(gas)) continue;
                            if (!level.getBlockState(gas).isAir()) continue;
                            level.setBlock(gas,
                                org.ffp.hbm1201nuclear.common.init.ModBlocks.GAS_RADON_DENSE
                                    .get().defaultBlockState(), 2);
                        }
                    }
                }
                RadiationSavedData.get(level).add(pos, 35.0D);
            }
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, 20);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos,
                     net.minecraft.util.RandomSource random) {
        emitRadiation(level, pos);
        if (level.getBlockState(pos).is(this)) {
            level.scheduleTick(pos, this, 20);
        }
    }

    private void emitRadiation(ServerLevel level, BlockPos pos) {
        double amount = switch (style) {
            case YELLOW -> 5.0D;
            case VITRIFIED -> 0.5D;
            default -> 0.0D;
        };
        if (amount > 0.0D) {
            RadiationSavedData.get(level).add(pos, amount);
        }
    }
}
