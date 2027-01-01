package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Old {@code WasteEarth} with the burning branch:
 * <ul>
 *   <li>walking sets the entity on fire for 5 s;</li>
 *   <li>every random tick (1/5 gate) the 3×3×3 neighbourhood is processed: grass/mycelium/waste
 *       ground becomes burning earth under open sky, leaves and bushes are removed, frozen dirt
 *       thaws back to dirt, and flammable blocks get fire above them;</li>
 *   <li>the block itself always turns into {@link ModBlocks#IMPACT_DIRT} at the end of the tick;</li>
 *   <li>a liquid or full solid block above puts it out (back to dirt).</li>
 * </ul>
 */
public class BurningEarthBlock extends Block {

    public BurningEarthBlock(BlockBehaviour.Properties properties) {
        super(properties.randomTicks());
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            living.setSecondsOnFire(5);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos target = pos.offset(dx, dy, dz);
                        BlockPos above = target.above();
                        BlockState ground = level.getBlockState(target);
                        BlockState cover = level.getBlockState(above);
                        if (cover.isSolidRender(level, above)) continue;

                        boolean burnable = ground.is(Blocks.GRASS_BLOCK)
                            || ground.is(Blocks.MYCELIUM)
                            || ground.is(ModBlocks.WASTE_EARTH.get())
                            || ground.is(ModBlocks.WASTE_MYCELIUM.get())
                            || ground.is(ModBlocks.FROZEN_GRASS.get());
                        if (burnable && !level.isRainingAt(above)) {
                            level.setBlockAndUpdate(target,
                                ModBlocks.BURNING_EARTH.get().defaultBlockState());
                        }
                        if (ground.is(BlockTags.LEAVES) || ground.getBlock() instanceof BushBlock) {
                            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                        }
                        if (ground.is(ModBlocks.FROZEN_DIRT.get())) {
                            level.setBlockAndUpdate(target, Blocks.DIRT.defaultBlockState());
                        }
                        boolean vegetation = cover.is(BlockTags.LEAVES)
                            || cover.getBlock() instanceof BushBlock;
                        if (!vegetation && cover.isAir()
                            && ground.isFlammable(level, target, Direction.UP)) {
                            level.setBlockAndUpdate(above, Blocks.FIRE.defaultBlockState());
                        }
                    }
                }
            }
        }
        // Old updateTick ended by replacing itself with impact dirt every tick.
        level.setBlockAndUpdate(pos, ModBlocks.IMPACT_DIRT.get().defaultBlockState());
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        BlockPos above = pos.above();
        BlockState cover = level.getBlockState(above);
        if (cover.liquid() || cover.isSolidRender(level, above)) {
            level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + 1.1D;
        double z = pos.getZ() + random.nextDouble();
        level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0D, 0.0D, 0.0D);
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 0.0D, 0.0D);
    }
}
