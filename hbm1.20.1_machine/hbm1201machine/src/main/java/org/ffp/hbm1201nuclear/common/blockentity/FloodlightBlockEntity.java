package org.ffp.hbm1201nuclear.common.blockentity;

import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.api.energy.HbmEnergyStorage;
import com.fireflytech.core.common.blockentity.EnergyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.block.FloodlightBlock;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityFloodlight} (energy part): a 10k FE buffer that pays 100 FE per tick
 * while it can afford to stay lit.
 */
public class FloodlightBlockEntity extends EnergyBlockEntity {

    public static final long CAPACITY = 10_000L;
    public static final long RECEIVE = 1_000L;
    public static final long COST_PER_TICK = 100L;

    public FloodlightBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLOODLIGHT.get(), pos, state, makeStorage());
    }

    /** Kept out of the constructor: inline {@code new} next to the super call trips the dev
     * monitor's verifier ("Stack map does not match the one at exception handler"). */
    private static EnergyStorage64 makeStorage() {
        return new EnergyStorage64(CAPACITY, RECEIVE, 0L);
    }

    public HbmEnergyStorage energyStorage() {
        return energy;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FloodlightBlockEntity be) {
        if (level.isClientSide) return;
        boolean lit = false;
        if (be.energy instanceof EnergyStorage64 storage
            && storage.getEnergyStoredLong() >= COST_PER_TICK) {
            storage.consumeEnergyInternal(COST_PER_TICK);
            lit = true;
        }
        if (state.getValue(FloodlightBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(FloodlightBlock.LIT, lit), 3);
        }
    }
}
