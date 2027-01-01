package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * RBMK cooler: every 60 ticks consumes 50 mB of cold perfluoromethyl and removes 200 heat from
 * every column in the 5x5 area around it (old {@code TileEntityRBMKCooler}).
 */
public class RbmkCoolerBlockEntity extends RbmkFluidColumnBlockEntity {

    public static final int CAPACITY = 4_000;
    public static final int INTERVAL = 60;
    public static final int COLD_PER_CYCLE = 50;
    public static final double HEAT_PER_COLUMN = 200.0D;

    private int timer;

    public RbmkCoolerBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected HbmFluidTank createFeedTank() {
        return new HbmFluidTank(RbmkFluids.of("perfluoromethyl_cold"), CAPACITY, 2,
            HbmFluidTank.Mode.INPUT);
    }

    @Override
    protected HbmFluidTank createProductTank() {
        return new HbmFluidTank(RbmkFluids.of("perfluoromethyl"), CAPACITY, 2,
            HbmFluidTank.Mode.OUTPUT);
    }

    @Override
    public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
        super.onReactorTick(view, context);
        if (level == null || level.isClientSide) return;
        if (++timer < INTERVAL) return;
        timer = 0;

        if (feed.getAmount() < COLD_PER_CYCLE
            || product.getCapacity() - product.getAmount() < COLD_PER_CYCLE) {
            return;
        }

        feed.setAmount(feed.getAmount() - COLD_PER_CYCLE);
        product.addInternal(COLD_PER_CYCLE);

        BlockPos center = worldPosition;
        for (RbmkColumn column : view.columns()) {
            BlockPos pos = column.pos();
            if (pos.getY() != center.getY()) continue;
            if (Math.abs(pos.getX() - center.getX()) > 2) continue;
            if (Math.abs(pos.getZ() - center.getZ()) > 2) continue;
            column.removeHeat(HEAT_PER_COLUMN);
            if (column.heat() < 20.0D) column.addHeat(20.0D - column.heat());
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("rbmkCoolerTimer", timer);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        timer = tag.getInt("rbmkCoolerTimer");
    }
}
