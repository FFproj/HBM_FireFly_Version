package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Old {@code BlockTaint}: the spreading taint from the taint barrel.
 *
 * <p>Sixteen growth levels: a block spreads to nearby solid blocks (level +1, or +3 where nothing
 * next to the target is open) with a 25% chance per position inside a small diamond. Living
 * entities walking through are slowed and poisoned; the old custom taint potion is approximated
 * with poison plus nausea. Tainted creeper/crab conversions are not ported.</p>
 */
public class TaintBlock extends Block {

    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 15);
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 12.0D, 16.0D);

    public TaintBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GRAY)
            .strength(15.0F, 10.0F)
            .sound(SoundType.SOUL_SAND)
            .noOcclusion()
            .noLootTable()
            .randomTicks());
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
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

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int meta = state.getValue(LEVEL);
        if (meta >= 15) return;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = -3; i <= 3; i++) {
            for (int j = -3; j <= 3; j++) {
                for (int k = -3; k <= 3; k++) {
                    if (Math.abs(i) + Math.abs(j) + Math.abs(k) > 4) continue;
                    if (random.nextFloat() > 0.25F) continue;
                    cursor.set(pos.getX() + i, pos.getY() + j, pos.getZ() + k);
                    if (!level.hasChunkAt(cursor)) continue;
                    BlockState target = level.getBlockState(cursor);
                    if (target.isAir() || target.is(Blocks.BEDROCK)) continue;

                    int targetMeta = meta + 1;
                    boolean open = false;
                    for (Direction direction : Direction.values()) {
                        if (level.getBlockState(cursor.relative(direction)).isAir()) {
                            open = true;
                            break;
                        }
                    }
                    if (!open) targetMeta = meta + 3;
                    if (targetMeta > 15) continue;
                    if (target.getBlock() == this && target.getValue(LEVEL) >= targetMeta) {
                        continue;
                    }
                    level.setBlock(cursor, defaultBlockState().setValue(LEVEL, targetMeta), 3);
                }
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.6D, 1.0D, 0.6D));
        if (!(entity instanceof LivingEntity living)) return;
        if (level.random.nextInt(50) != 0) return;
        // Old BlockTaint: 15s of the taint potion with level = 15 - meta.
        int amplifier = Math.min(15, 15 - state.getValue(LEVEL));
        living.addEffect(new MobEffectInstance(
            org.ffp.hbm1201nuclear.common.init.ModEffects.TAINT.get(), 15 * 20, amplifier));
    }
}
