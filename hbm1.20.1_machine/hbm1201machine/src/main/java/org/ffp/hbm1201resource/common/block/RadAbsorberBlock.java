package org.ffp.hbm1201resource.common.block;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1090/1093: old {@code BlockAbsorber} tiers. Every ten ticks it removes its tier amount from the
 * chunk radiation field and reschedules itself, matching 1.7/CE {@code decrementRad}.
 *
 * <p>1090 implemented the base tier (2.5 RAD/s); 1093 adds the three CE tiers: red 10, green 100,
 * pink 10,000 RAD/s.</p>
 */
public class RadAbsorberBlock extends Block {

    public static final float BASE_AMOUNT = 2.5F;
    public static final int TICK_RATE = 10;

    private final float absorbAmount;

    public RadAbsorberBlock(Properties properties) {
        this(properties, BASE_AMOUNT);
    }

    public RadAbsorberBlock(Properties properties, float absorbAmount) {
        super(properties);
        this.absorbAmount = absorbAmount;
    }

    public float absorbAmount() {
        return absorbAmount;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ChunkPos chunk = new ChunkPos(pos);
        double current = RadiationSystem.field(level, chunk);
        if (current > 0.0D) {
            RadiationSystem.setField(level, chunk, Math.max(0.0D, current - absorbAmount));
        }
        level.scheduleTick(pos, this, TICK_RATE);
    }
}
