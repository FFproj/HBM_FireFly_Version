package org.ffp.hbm1201machine.common.reactor.fusion;

import com.fireflytech.core.api.energy.SimpleEnergyStorage;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Plasma 1.35 FE per unit; below 5M plasma the output is halved. Uses 50 mB cold coolant. */
public class FusionMhdtBlockEntity extends BlockEntity
    implements IFusionReceiver, FluidPortRoleProvider {

    public static final double EFFICIENCY = 1.35D;
    public static final long MINIMUM_PLASMA = 5_000_000L;
    public static final int COOLANT_USE = 50;
    public static final int TANK_CAPACITY = 4_000;

    private final SimpleEnergyStorage energy = new SimpleEnergyStorage(1_000_000_000,
        1_000_000_000, 1_000_000_000);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energy);
    private final HbmFluidTank cold = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("perfluoromethyl_cold", "hbm1201resource"),
        TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank hot = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("perfluoromethyl", "hbm1201resource"),
        TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler handler = FluidHandlers.both(cold, hot);
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> handler);
    private long plasmaEnergy;

    public FusionMhdtBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUSION_MHDT.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (plasmaEnergy > 0L && cold.getAmount() >= COOLANT_USE
            && hot.getAmount() + COOLANT_USE <= hot.getCapacity()) {
            long power = (long) Math.floor(plasmaEnergy * EFFICIENCY);
            if (plasmaEnergy < MINIMUM_PLASMA) power /= 2L;
            energy.addEnergyInternal(power);
            cold.setAmount(cold.getAmount() - COOLANT_USE);
            hot.setAmount(hot.getAmount() + COOLANT_USE);
            setChanged();
        }
        plasmaEnergy = 0L;
    }

    @Override
    public void receiveFusionPower(long power, double neutronFlux, float r, float g, float b) {
        plasmaEnergy = power;
    }

    public long plasmaEnergy() {
        return plasmaEnergy;
    }

    public long energyStored() {
        return energy.getEnergyStoredLong();
    }

    public HbmFluidTank coldTank() {
        return cold;
    }

    public HbmFluidTank hotTank() {
        return hot;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) return energyCapability.cast();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
        fluidCapability.invalidate();
    }

    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("mhdtEnergy", energy.getEnergyStoredLong());
        tag.putLong("mhdtPlasma", plasmaEnergy);
        cold.writeTo(tag, "mhdtCold");
        hot.writeTo(tag, "mhdtHot");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy.addEnergyInternal(tag.getLong("mhdtEnergy"));
        plasmaEnergy = tag.getLong("mhdtPlasma");
        cold.readFrom(tag, "mhdtCold");
        hot.readFrom(tag, "mhdtHot");
    }
}
