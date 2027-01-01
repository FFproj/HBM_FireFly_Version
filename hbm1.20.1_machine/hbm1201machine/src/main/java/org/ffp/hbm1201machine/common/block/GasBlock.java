package org.ffp.hbm1201machine.common.block;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.config.FeatureConfig;

/**
 * Old {@code BlockGasBase} family: invisible replaceable gas clouds that spread to air, apply a
 * per-type effect and slowly dissipate. Simplified where the port lacks the old counters (coal
 * dust and asbestos apply mining fatigue instead of black-lung/asbestos accumulation).
 */
public class GasBlock extends Block {

    public enum Kind {
        CHLORINE, COAL, ASBESTOS, MONOXIDE, FLAMMABLE, EXPLOSIVE, RADON_TOMB
    }

    private final Kind kind;

    public GasBlock(Kind kind) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.NONE)
            .noCollission()
            .noOcclusion()
            .replaceable()
            .instabreak()
            .sound(SoundType.SNOW)
            .randomTicks());
        this.kind = kind;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Feature gate (分析/1030): no spread/combustion; clouds left over from a previous
        // configuration are cleaned up on their next random tick.
        if (!FeatureConfig.gasHazardsEnabled()) {
            level.removeBlock(pos, false);
            return;
        }
        if (kind == Kind.FLAMMABLE || kind == Kind.EXPLOSIVE) {
            for (Direction dir : Direction.values()) {
                if (isFireSource(level.getBlockState(pos.relative(dir)))) {
                    combust(level, pos);
                    return;
                }
            }
        }
        if (random.nextInt(dissipation()) == 0) {
            level.removeBlock(pos, false);
            return;
        }
        Direction dir = pickDirection(random);
        BlockPos next = pos.relative(dir);
        if (level.getBlockState(next).isAir() && random.nextBoolean()) {
            level.setBlockAndUpdate(next, defaultBlockState());
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos,
                             net.minecraft.world.entity.Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (!FeatureConfig.gasHazardsEnabled()) return;
        switch (kind) {
            case CHLORINE -> {
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 2));
                living.addEffect(new MobEffectInstance(MobEffects.WITHER, 20, 1));
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 1));
                living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 600, 2));
            }
            case MONOXIDE -> entity.hurt(level.damageSources().magic(), 1.0F);
            case ASBESTOS -> living.addEffect(
                new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0));
            case COAL -> living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 0));
            case RADON_TOMB -> {
                if (level.random.nextInt(20) == 0) {
                    RadiationSystem.pulseArea(level, pos, 0.2D, 3.0D);
                }
            }
            case FLAMMABLE, EXPLOSIVE -> {
                if (entity.isOnFire()) combust((ServerLevel) level, pos);
            }
        }
    }

    private int dissipation() {
        return switch (kind) {
            case CHLORINE -> 10;
            case MONOXIDE -> 100;
            case ASBESTOS -> 50;
            case COAL -> 20;
            case FLAMMABLE, EXPLOSIVE -> 20;
            case RADON_TOMB -> 350;
        };
    }

    private Direction pickDirection(RandomSource random) {
        int roll = random.nextInt(10);
        return switch (kind) {
            case MONOXIDE, RADON_TOMB -> roll < 6 ? Direction.DOWN
                : Direction.values()[random.nextInt(6)];
            case CHLORINE -> roll < 6 ? Direction.UP : Direction.values()[random.nextInt(6)];
            case FLAMMABLE, EXPLOSIVE -> roll < 6
                ? (random.nextBoolean() ? Direction.UP : Direction.DOWN)
                : Direction.values()[random.nextInt(6)];
            default -> Direction.values()[random.nextInt(6)];
        };
    }

    private void combust(ServerLevel level, BlockPos pos) {
        level.removeBlock(pos, false);
        if (kind == Kind.EXPLOSIVE) {
            level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                3.0F, Level.ExplosionInteraction.TNT);
        } else if (level.getBlockState(pos).isAir()) {
            level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
        }
    }

    private static boolean isFireSource(BlockState state) {
        return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.LAVA)
            || state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)
            || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE);
    }
}
