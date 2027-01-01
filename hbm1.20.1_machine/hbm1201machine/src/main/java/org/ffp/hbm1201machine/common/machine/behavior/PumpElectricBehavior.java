package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.world.MultiblockHelper;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.menu.PumpElectricMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Electric water pump, simplified from the old {@code TileEntityMachinePumpElectric}:
 * {@code electricSpeed = 10,000 mB/t}, {@code 1,000 HE/t}, internal tank {@code electricSpeed*100}
 * = 1,000,000 mB. The old ground check (grass/dirt/sand within 3x3x4 below, y <= 70) is
 * deliberately omitted for P2 — it only gated where the pump can be placed, not how it works.
 *
 * <p>The pump is a fluid <em>provider</em>: its tank is drained by {@code FluidNet} into adjacent
 * pipe/tank networks. Consumers (boilers, etc.) arrive in P4.
 */
public final class PumpElectricBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "pump_electric";
    public static final int WATER_PER_TICK = 10_000;
    public static final long FE_PER_TICK = 1_000;
    public static final int CAPACITY = 1_000_000;
    public static final int TIER = 3;

    // OUTPUT-only: the net may drain it, never fill it (prevents pump <-> tank oscillation).
    private final HbmFluidTank water = new HbmFluidTank(Fluids.WATER, CAPACITY, TIER, HbmFluidTank.Mode.OUTPUT);

    /** Per-face output-only configuration; INPUT/NONE expose nothing. */
    private final FluidPortConfig portConfig = new FluidPortConfig();

    /** One battery slot; the pump drains it into its FE buffer. */
    private final ItemStackHandler battery = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            batteryDirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(battery)
        .insertAllSides(0).extractAllSides(0).build();

    private boolean batteryDirty;
    private boolean running;

    public HbmFluidTank tank() {
        return water;
    }

    public ItemStackHandler batteryInventory() {
        return battery;
    }

    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean renderWorking() {
        return running;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 0;
    }

    @Override
    public int renderSpeed() {
        return running ? 1 : 0;
    }

    @Override
    public void serverTick(MachineHost be) {
        if (batteryDirty) {
            be.setChanged();
            batteryDirty = false;
        }
        dischargeBattery(be);
        running = false;
        if (water.isFull()) return;
        if (be.getEnergyStoredLong() < FE_PER_TICK) return;
        be.extractEnergyLong(FE_PER_TICK);
        water.addInternal(WATER_PER_TICK);
        running = true;
        be.setChanged();
    }

    /** Move up to the battery item's discharge rate into the machine buffer. */
    private void dischargeBattery(MachineHost be) {
        ItemStack stack = battery.getStackInSlot(0);
        if (stack.isEmpty()) return;
        // No artificial per-tick cap: the host buffer is the only limit (matches the old loop).
        if (MachineItemInteractions.dischargeItem(be, stack, Integer.MAX_VALUE) > 0) {
            battery.setStackInSlot(0, stack);
        }
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new PumpElectricMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public IFluidHandler fluidHandler() {
        return water;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return portConfig.view(side, null, water, water);
    }

    @Override
    public FluidSideMode fluidSideMode(Direction side) {
        return portConfig.mode(side);
    }

    @Override
    public boolean setFluidSideMode(Direction side, FluidSideMode mode) {
        portConfig.set(side, mode);
        batteryDirty = true;
        return true;
    }

    @Override
    public @Nullable IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                                       @Nullable Direction side) {
        List<Direction> localDirs = MachinePortDirections.of(MACHINE, offset);
        if (localDirs == null || localDirs.isEmpty()) return fluidHandler(side);
        BlockState state = be.getLevel().getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : Direction.NORTH;
        Rotation rotation = MultiblockHelper.rotation(facing);
        List<Direction> worldDirs = new java.util.ArrayList<>(localDirs.size());
        for (Direction local : localDirs) worldDirs.add(rotation.rotate(local));
        return portConfig.viewForPorts(worldDirs, side, null, water, water);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, MACHINE, offset), side,
            null, water, water);
    }

    @Override
    public ItemStackHandler itemHandler() {
        return battery;
    }

    @Override
    public net.minecraftforge.items.IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public Fluid fluidType() {
        return Fluids.WATER;
    }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(water);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        water.writeTo(tag, "water");
        tag.put("battery", battery.serializeNBT());
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        water.readFrom(tag, "water");
        if (tag.contains("battery")) battery.deserializeNBT(tag.getCompound("battery"));
        portConfig.load(tag);
    }
}
