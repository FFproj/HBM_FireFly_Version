package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.common.radiation.RadiationExposure;

/**
 * Old {@code ToxicBlock}, the old toxic fluid: sticky, heavily radioactive and it drags entities
 * to a crawl.
 *
 * <p>The port models the source fluid as a solid block for now (the fluid line is separate): it
 * has no collision, contaminates anything inside it and keeps the old web-like slowdown.</p>
 */
public class ToxicBlock extends Block {

    public ToxicBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .strength(0.5F, 500.0F)
            .sound(SoundType.SLIME_BLOCK)
            .noOcclusion()
            .noLootTable()
            .isViewBlocking((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, net.minecraft.world.level.Level level,
                             BlockPos pos, Entity entity) {
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.1D, 0.1D, 0.1D));
        if (!(entity instanceof LivingEntity living)) return;
        RadiationExposure.contaminate(living, 1.0D);
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
    }
}
