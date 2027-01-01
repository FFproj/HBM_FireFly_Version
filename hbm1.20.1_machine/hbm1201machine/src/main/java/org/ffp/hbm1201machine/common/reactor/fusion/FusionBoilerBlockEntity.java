package org.ffp.hbm1201machine.common.reactor.fusion;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Water 32,000 mB -> superhot steam 32,000 mB, 300 TU per mB (old fusion boiler step). */
public class FusionBoilerBlockEntity extends BlockEntity
    implements IFusionReceiver, FluidPortRoleProvider {

    public static final int CAPACITY = 32_000;
    public static final int HEAT_PER_MB = 300;

    private final HbmFluidTank water = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("water", "minecraft"),
        CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank steam = new HbmFluidTank(
        FluidIds.byNameOrWaterWithNamespace("superhotsteam", "hbm1201resource"),
        CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler handler = com.fireflytech.core.api.fluid.FluidHandlers.both(
        water, steam);
    private final LazyOptional<IFluidHandler> capability = LazyOptional.of(() -> handler);
    private long lastPower;

    public FusionBoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUSION_BOILER.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (lastPower > 0L && level.getGameTime() % 20L == 0L) setChanged();
        lastPower = 0L;
    }

    @Override
    public void receiveFusionPower(long power, double neutronFlux, float r, float g, float b) {
        if (level == null || level.isClientSide) return;
        lastPower = power;
        int waterCycles = Math.min(water.getAmount(), steam.getCapacity() - steam.getAmount());
        int cycles = (int) Math.min(power / HEAT_PER_MB, waterCycles);
        if (cycles <= 0) return;
        water.setAmount(water.getAmount() - cycles);
        steam.setAmount(steam.getAmount() + cycles);
        setChanged();
    }

    public HbmFluidTank waterTank() {
        return water;
    }

    public HbmFluidTank steamTank() {
        return steam;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) return this.capability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        capability.invalidate();
    }

    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        water.writeTo(tag, "boilerWater");
        steam.writeTo(tag, "boilerSteam");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        water.readFrom(tag, "boilerWater");
        steam.readFrom(tag, "boilerSteam");
    }
}
