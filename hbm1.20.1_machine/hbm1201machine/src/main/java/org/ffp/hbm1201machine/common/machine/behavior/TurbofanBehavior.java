package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.TurbofanMenu;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Turbofan jet engine, first-pass port of {@code TileEntityMachineTurbofan}: 24,000 mB AERO fuel,
 * 1,000,000 FE, 1 mB/t burn, 3,850 FE/mB (kerosene combustion / 1000). The upgrade/afterburner
 * slot, blood tank, entity suction/damage, particles and pollution are not ported; afterburner
 * is fixed at 0, so the output is {@code burnValue * 1}.
 */
public final class TurbofanBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "machine_turbofan";
    public static final int SLOT_COUNT = 5;
    public static final int CONTAINER_IN = 0;
    public static final int CONTAINER_OUT = 1;
    public static final int AFTERBURNER_SLOT = 2;
    public static final int BATTERY_SLOT = 3;
    public static final int IDENTIFIER_SLOT = 4;
    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 1_000_000L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case CONTAINER_IN ->
                    stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case AFTERBURNER_SLOT -> stack.getItem() instanceof UpgradeItem upgrade
                    && "AFTERBURN".equals(upgrade.upgradeType());
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case IDENTIFIER_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == IDENTIFIER_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(CONTAINER_IN, BATTERY_SLOT, IDENTIFIER_SLOT)
        .extractAllSides(CONTAINER_OUT, BATTERY_SLOT, IDENTIFIER_SLOT)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(TANK_CAPACITY, TANK_TIER);
    private final Tanks tanks = new Tanks();

    private boolean running;
    private boolean dirty;
    private int lastOutput;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public boolean isRunning() { return running; }
    public int lastOutput() { return lastOutput; }

    /** Old {@code upgradeManager.getLevel(AFTERBURN)}, capped at 3. */
    public int afterburnerLevel() {
        return MachineUpgrades.level(inventory, new int[]{AFTERBURNER_SLOT},
            UpgradeType.AFTERBURN);
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        applyIdentifier();
        transferContainer();
        dischargeBattery(be);

        lastOutput = 0;
        running = false;
        boolean redstone = level.hasNeighborSignal(be.getBlockPos());
        FluidInfo info = fuelInfo();
        long burnValue = info == null ? 0L : info.combustionEnergy() / 1_000L;
        boolean aero = info != null && info.fuelGrade() == FluidInfo.FuelGrade.AERO;
        if (!redstone && aero && burnValue > 0 && tank.getAmount() > 0) {
            int afterburner = afterburnerLevel();
            int amount = Math.min(1 + afterburner, tank.getAmount());
            double multiplier = 1.0D + Math.min(afterburner / 3.0D, 4.0D);
            tank.setAmount(tank.getAmount() - amount);
            int output = (int) Math.min(Integer.MAX_VALUE,
                burnValue * amount * multiplier);
            be.addEnergyLong(output);
            // Old TileEntityMachineTurbofan: pollute(BURN, amountToBurn * 5) every 20 ticks.
            if (level.getGameTime() % 20L == 0L) {
                PollutionSystem.burnFluid(level, be.getBlockPos(), tank.getFluid(),
                    amount * 5.0F);
            }
            lastOutput = output;
            running = true;
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void applyIdentifier() {
        if (!tank.isEmpty()) return;
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_SLOT);
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return;
        if (!item.hasExplicitFluid(identifier)) return;
        Fluid selected = item.selected(identifier);
        if (selected != null && selected != tank.getFluid()) {
            tank.setFluid(selected);
            dirty = true;
        }
    }

    private void transferContainer() {
        ItemStack input = inventory.getStackInSlot(CONTAINER_IN);
        if (input.isEmpty()) return;
        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, tank, 1_000);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, CONTAINER_OUT, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, tank, 1_000);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) {
            ItemSlotUtil.insert(inventory, CONTAINER_OUT, moved.container());
        }
        input.shrink(1);
        inventory.setStackInSlot(CONTAINER_IN, input.isEmpty() ? ItemStack.EMPTY : input);
        dirty = true;
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    @Nullable
    private FluidInfo fuelInfo() {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return null;
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? null : FluidTraits.get(key.getPath());
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return tank.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /**
     * Explicit port role (分析/215 S5): the fuel tank is filled by pipes and burned internally;
     * the burn is not a drain through the port, so the port stays a transceiver.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset,
                                       @Nullable Direction side) {
        return FluidPortRole.BOTH;
    }

    /** A typed turbofan only joins its own fluid graph; an untyped one stays in every network. */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return fluidTypes();
        return List.of(fluid);
    }

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new TurbofanMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new java.util.ArrayList<>(4);
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty"
            : new FluidStack(fluid, 1).getDisplayName().getString();
        lines.add("§6→ §f" + name + ": " + tank.getAmount() + "/" + tank.getCapacity());
        lines.add("§bOutput: §f" + lastOutput + " FE/t");
        lines.add("§7Afterburner: §f" + afterburnerLevel() + "/3");
        lines.add("§7State: " + (running ? "§aBurning" : "§8Idle"));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
    }

    @Override public boolean renderWorking() { return running; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int index) { return tank.getFluidStack(); }
        @Override public int getTankCapacity(int index) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return tank.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "turbofan"; }
    }
}
