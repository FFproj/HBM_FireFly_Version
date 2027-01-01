package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.radiation.RadiationSystem;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * The community edition's sellafite family ({@code BlockHazard} + {@code addRadiation} /
 * {@code addFire}): the molten, progressively hotter radioactive deposits left by a meltdown.
 *
 * <p>Old behaviour kept here:</p>
 * <ul>
 *   <li>every random tick ({@code 60 + rand(500)}, the old {@code tickRate}) the block adds
 *       {@code radiation * 0.1} to its chunk radiation field;</li>
 *   <li>walking on it applies the radiation potion for 30 s with the old amplifier
 *       ({@code meta < 5 ? meta : meta * 2});</li>
 *   <li>{@code fire > 0} sets the entity on fire ({@code sellafield_3}=2 s,
 *       {@code _4}=10 s, core=15 s) and shows the old flame/lava particles.</li>
 * </ul>
 *
 * <p>Old {@code BlockSellafield} also cooled down on random ticks (level - 1, then slaked) and
 * recoloured its texture per level. The community edition replaced that with seven separate
 * blocks and fixed textures; this port follows the community edition.</p>
 */
public class SellafieldBlock extends Block {

    private final float radiation;
    private final int walkingLevel;
    private final int fireSeconds;

    public SellafieldBlock(BlockBehaviour.Properties properties, float radiation, int walkingLevel,
                           int fireSeconds) {
        super(properties);
        this.radiation = radiation;
        this.walkingLevel = walkingLevel;
        this.fireSeconds = fireSeconds;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && this.radiation > 0.0F) {
            level.scheduleTick(pos, this, delay(level.random));
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.radiation <= 0.0F) return;
        RadiationSystem.pulse(level, pos, this.radiation * 0.1D);
        if (NuclearConfig.sellafieldCooling) {
            // Old BlockSellafield.updateTick: 1/25 at level 0, 1/15 above it.
            int chance = this == ModBlocks.SELLAFIELD_0.get() ? 25 : 15;
            if (random.nextInt(chance) == 0) {
                Block next = cooledBlock();
                if (next != null) {
                    level.setBlock(pos, next.defaultBlockState(), 2);
                    level.scheduleTick(pos, next, delay(level.random));
                    return;
                }
            }
        }
        level.scheduleTick(pos, this, delay(random));
    }

    /** Old sellafield meta chain: core -> _4 -> _3 -> _2 -> _1 -> _0 -> slaked. */
    private Block cooledBlock() {
        if (this == ModBlocks.SELLAFIELD_CORE.get()) return ModBlocks.SELLAFIELD_4.get();
        if (this == ModBlocks.SELLAFIELD_4.get()) return ModBlocks.SELLAFIELD_3.get();
        if (this == ModBlocks.SELLAFIELD_3.get()) return ModBlocks.SELLAFIELD_2.get();
        if (this == ModBlocks.SELLAFIELD_2.get()) return ModBlocks.SELLAFIELD_1.get();
        if (this == ModBlocks.SELLAFIELD_1.get()) return ModBlocks.SELLAFIELD_0.get();
        if (this == ModBlocks.SELLAFIELD_0.get()) return ModBlocks.SELLAFIELD_SLAKED.get();
        return null;
    }

    /** Old {@code BlockHazard.addRadiation}: {@code radIn = value * 0.1}. */
    private static int delay(RandomSource random) {
        return 60 + random.nextInt(500);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            // Old BlockSellafield.onEntityWalking: 30 s, amplifier = level (core doubles it).
            ModEffects.giveRadiation(living, 30 * 20, this.walkingLevel);
        }
        if (this.fireSeconds > 0) {
            entity.setSecondsOnFire(this.fireSeconds);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (this.fireSeconds > 0) {
            entity.setSecondsOnFire(this.fireSeconds);
        }
    }

    /** Old {@code ExtDisplayEffect.FLAMES} / {@code LAVA}: the hottest variants smoulder. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (this.fireSeconds <= 0 || random.nextInt(4) != 0) return;
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + 1.1D;
        double z = pos.getZ() + random.nextDouble();
        level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0D, 0.0D, 0.0D);
        if (random.nextInt(8) == 0) {
            level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0D, 0.0D, 0.0D);
        }
    }
}
