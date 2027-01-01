package org.ffp.hbm1201machine.common.reactor.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Stores the last plasma packet so the collector/coupler can be inspected by the selftest. */
public class FusionReceiverBlockEntity extends BlockEntity implements IFusionReceiver {

    private final FusionReceiverBlock.Kind kind;
    private long lastPower;
    private double lastFlux;

    public FusionReceiverBlockEntity(BlockPos pos, BlockState state,
                                     FusionReceiverBlock.Kind kind) {
        super(ModBlockEntities.FUSION_RECEIVER.get(), pos, state);
        this.kind = kind;
    }

    public FusionReceiverBlock.Kind kind() {
        return kind;
    }

    public long lastPower() {
        return lastPower;
    }

    public double lastFlux() {
        return lastFlux;
    }

    @Override
    public void receiveFusionPower(long power, double neutronFlux, float r, float g, float b) {
        lastPower = power;
        lastFlux = neutronFlux;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("fusionPower", lastPower);
        tag.putDouble("fusionFlux", lastFlux);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        lastPower = tag.getLong("fusionPower");
        lastFlux = tag.getDouble("fusionFlux");
    }
}
