package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import com.fireflytech.core.common.radiation.RadiationExposure;

/**
 * Old {@code Balefire}: the green flame at the bottom of a Balefire shaft.
 *
 * <p>It is <b>fire</b>, not a decorative block: old {@code Balefire extends BlockFire} and only
 * replaced the placed block in {@code updateTick}, so the flame spreads through flammable
 * neighbours, ages (metadata 0-15), is encouraged by nearby flammables and dies when it has
 * nothing left to burn. This port keeps that logic on top of {@link BaseFireBlock} and Forge's
 * per-state flammability data (the same table vanilla fire uses), with every placed flame being a
 * {@code balefire} block instead of {@code Blocks.FIRE}.</p>
 *
 * <p>The spread can be turned off with {@code nuke.balefireSpreads=false}: the shafts place
 * thousands of flames, and in a forest the old behaviour really does burn the whole area (that is
 * what the bomb is supposed to do, but it costs TPS).</p>
 */
public class BalefireBlock extends BaseFireBlock {

    /** Old fire metadata 0-15. */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_15;

    /** Old {@code PotionEffect(HbmPotion.radiation, 5 * 20, 9)}: level X radiation. */
    private static final double RADIATION_PER_TICK = 2.0D;

    /** Old {@code tickRate} + random(10). */
    private static final int TICK_DELAY = 30;

    public BalefireBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .strength(0.0F)
            .sound(SoundType.WOOL)
            .lightLevel(state -> 15)
            .noCollission()
            .noOcclusion()
            .randomTicks()
            .replaceable(), 1.0F);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    /** Always this block (the base class would place vanilla fire/soul fire). */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState();
    }

    /** Only used by {@link BaseFireBlock#animateTick}; the air/flammable tests do the real work. */
    @Override
    protected boolean canBurn(BlockState state) {
        return !state.isAir() && !state.is(this);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return solidTop(level, pos) || canNeighborBurn(level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, getFireTickDelay(level.random));
        }
    }

    /** Old {@code Balefire#updateTick}, with every placed fire being a balefire block. */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;

        if (!state.canSurvive(level, pos)) {
            level.removeBlock(pos, false);
            return;
        }

        int age = state.getValue(AGE);
        if (age < 15) {
            level.scheduleTick(pos, this, getFireTickDelay(random));
        }

        if (!canNeighborBurn(level, pos) && !solidTop(level, pos)) {
            level.removeBlock(pos, false);
            return;
        }
        if (age >= 15 || !NuclearConfig.balefireSpreads) return;

        tryCatchFire(level, pos.east(), 500, random, age, Direction.WEST);
        tryCatchFire(level, pos.west(), 500, random, age, Direction.EAST);
        tryCatchFire(level, pos.below(), 300, random, age, Direction.UP);
        tryCatchFire(level, pos.above(), 300, random, age, Direction.DOWN);
        tryCatchFire(level, pos.south(), 500, random, age, Direction.SOUTH);
        tryCatchFire(level, pos.north(), 500, random, age, Direction.NORTH);

        // Old 3x3x(6) encouragement loop: air positions with flammable neighbours catch fire.
        int difficulty = level.getDifficulty().getId();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -1; dy <= 4; dy++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;

                    int fireLimit = 100;
                    if (dy > 1) {
                        fireLimit += (dy - 1) * 100;
                    }

                    BlockPos target = pos.offset(dx, dy, dz);
                    if (!level.isLoaded(target)) continue;
                    BlockState targetState = level.getBlockState(target);

                    if (targetState.is(this) && targetState.getValue(AGE) > age + 1) {
                        level.setBlock(target, defaultBlockState().setValue(AGE, age + 1), 3);
                        continue;
                    }

                    int encourage = chanceOfNeighborsEncouragingFire(level, target);
                    if (encourage > 0) {
                        int adjusted = (encourage + 40 + difficulty * 7) / (age + 30);
                        if (adjusted > 0 && random.nextInt(fireLimit) <= adjusted) {
                            level.setBlock(target, defaultBlockState().setValue(AGE, age + 1), 3);
                        }
                    }
                }
            }
        }
    }

    /** Old {@code tryCatchFire}: flammability roll, then a balefire block (TNT primes). */
    private void tryCatchFire(ServerLevel level, BlockPos pos, int chance, RandomSource random,
                              int age, Direction face) {
        if (!level.isLoaded(pos)) return;
        BlockState state = level.getBlockState(pos);
        int flammability = state.getFlammability(level, pos, face);
        if (random.nextInt(chance) >= flammability) return;

        if (state.is(Blocks.TNT)) {
            TntBlock.explode(level, pos);
            return;
        }
        level.setBlock(pos, defaultBlockState().setValue(AGE, Math.min(15, age + 1)), 3);
    }

    /** Old {@code canNeighborBurn}. */
    private boolean canNeighborBurn(BlockGetter level, BlockPos pos) {
        return isFlammable(level, pos.east(), Direction.WEST)
            || isFlammable(level, pos.west(), Direction.EAST)
            || isFlammable(level, pos.below(), Direction.UP)
            || isFlammable(level, pos.above(), Direction.DOWN)
            || isFlammable(level, pos.south(), Direction.SOUTH)
            || isFlammable(level, pos.north(), Direction.NORTH);
    }

    private boolean isFlammable(BlockGetter level, BlockPos pos, Direction face) {
        return level.getBlockState(pos).isFlammable(level, pos, face);
    }

    private boolean solidTop(BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** Old {@code getChanceOfNeighborsEncouragingFire}. */
    private int chanceOfNeighborsEncouragingFire(BlockGetter level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) return 0;
        int spread = 0;
        spread = Math.max(spread, spread(level, pos.east(), Direction.WEST));
        spread = Math.max(spread, spread(level, pos.west(), Direction.EAST));
        spread = Math.max(spread, spread(level, pos.below(), Direction.UP));
        spread = Math.max(spread, spread(level, pos.above(), Direction.DOWN));
        spread = Math.max(spread, spread(level, pos.south(), Direction.SOUTH));
        spread = Math.max(spread, spread(level, pos.north(), Direction.NORTH));
        return spread;
    }

    private int spread(BlockGetter level, BlockPos pos, Direction face) {
        return level.getBlockState(pos).getFireSpreadSpeed(level, pos, face);
    }

    private static int getFireTickDelay(RandomSource random) {
        return TICK_DELAY + random.nextInt(10);
    }

    /** Old {@code onEntityCollidedWithBlock}: set on fire for 10 s + high radiation. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (level.isClientSide) return;
        entity.setSecondsOnFire(10);
        if (entity instanceof LivingEntity living) {
            RadiationExposure.contaminateBypass(living, RADIATION_PER_TICK);
        }
    }
}
