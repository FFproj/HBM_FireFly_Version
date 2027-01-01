package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.common.radiation.RadiationExposure;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code BlockGasRadonDense}: dense radon gas.
 *
 * <p>No collision, invisible on the client apart from the town-aura particles; anything inside is
 * contaminated and gets the radiation effect. It disperses on its own and turns grass below it
 * into waste earth, like the old gas block.</p>
 */
public class RadonGasBlock extends Block {

    public RadonGasBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.NONE)
            .strength(0.0F, 0.0F)
            .noOcclusion()
            .noLootTable()
            .replaceable()
            .isViewBlocking((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .randomTicks());
        registerDefaultState(stateDefinition.any());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof LivingEntity living)) return;
        RadiationExposure.contaminate(living, 0.5D);
        living.addEffect(new MobEffectInstance(ModEffects.RADIATION.get(), 15 * 20, 0,
            false, false, true));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos,
                           RandomSource random) {
        if (random.nextInt(20) == 0
            && level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
            level.setBlockAndUpdate(pos.below(),
                ModBlocks.WASTE_EARTH.get().defaultBlockState());
        }
        if (random.nextInt(30) == 0) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(ParticleTypes.MYCELIUM,
            pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
            pos.getZ() + random.nextDouble(), 0.0D, 0.0D, 0.0D);
    }
}
