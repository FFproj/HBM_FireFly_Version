package org.ffp.hbm1201machine.common.machine.behavior;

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
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.CombustionEngineMenu;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Combustion engine, ported from {@code TileEntityMachineCombustionEngine}: 24,000 mB fuel,
 * 2,500,000 FE, throttle 0-30 (2 mB/t per throttle step), piston-set efficiency table. Keeps the
 * old container/battery/identifier slots and the on/off + throttle GUI.
 */
public final class CombustionEngineBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_combustion_engine";
    public static final int SLOT_COUNT = 5;
    public static final int CONTAINER_IN = 0;
    public static final int CONTAINER_OUT = 1;
    public static final int PISTON_SLOT = 2;
    public static final int BATTERY_SLOT = 3;
    public static final int IDENTIFIER_SLOT = 4;
    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 2_500_000L;
    public static final int MAX_SETTING = 30;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case CONTAINER_IN -> stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case CONTAINER_OUT -> false;
                case PISTON_SLOT -> isPistonSet(stack);
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case IDENTIFIER_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == IDENTIFIER_SLOT || slot == PISTON_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(CONTAINER_IN, PISTON_SLOT, BATTERY_SLOT, IDENTIFIER_SLOT)
        .extractAllSides(CONTAINER_OUT, PISTON_SLOT, BATTERY_SLOT, IDENTIFIER_SLOT)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final Tanks tanks = new Tanks();

    private boolean isOn;
    private int setting;
    private boolean running;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public boolean isOn() { return isOn; }
    public int setting() { return setting; }
    public boolean isRunning() { return running; }

    public void toggle() {
        isOn = !isOn;
        dirty = true;
    }

    public void setSetting(int value) {
        setting = Math.max(0, Math.min(MAX_SETTING, value));
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        applyIdentifier();
        transferContainer();
        dischargeBattery(be);

        boolean active = isOn && setting > 0 && tank.getAmount() > 0
            && heatPerMb() > 0 && !inventory.getStackInSlot(PISTON_SLOT).isEmpty();
        running = false;
        if (active) {
            int toBurn = Math.min(tank.getAmount(), setting * 2);
            if (toBurn > 0) {
                long heat = Math.round(toBurn * heatPerMb());
                if (heat > 0) {
                    tank.setAmount(tank.getAmount() - toBurn);
                    be.addEnergyLong(heat);
                    // Old TileEntityMachineCombustionEngine: pollute(BURN, toBurn * 0.5) every 5 ticks.
                    if (level.getGameTime() % 5L == 0L) {
                        PollutionSystem.burnFluid(level, be.getBlockPos(), tank.getFluid(),
                            toBurn * 0.5F);
                    }
                    running = true;
                    dirty = true;
                }
            }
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

    /** Old piston-set efficiency table, indexed by FuelGrade ordinal. */
    public double pistonEfficiency() {
        ItemStack piston = inventory.getStackInSlot(PISTON_SLOT);
        if (piston.isEmpty()) return 0;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(piston.getItem());
        if (key == null) return 0;
        double[] table = switch (key.getPath()) {
            case "piston_set_steel" -> new double[]{1.0, 0.75, 0.25, 0.0, 0.0};
            case "piston_set_dura" -> new double[]{0.5, 1.0, 0.9, 0.5, 0.0};
            case "piston_set_desh" -> new double[]{0.0, 0.5, 1.0, 0.75, 0.0};
            case "piston_set_starmetal" -> new double[]{0.5, 0.75, 1.0, 0.9, 0.5};
            default -> new double[]{0.0, 0.0, 0.0, 0.0, 0.0};
        };
        FluidInfo info = fuelInfo();
        if (info == null) return 0;
        int index = info.fuelGrade().ordinal();
        return index >= 0 && index < table.length ? table[index] : 0;
    }

    /** Old {@code trait.getCombustionEnergy() / 10_000 * pistonEff}, per mB. */
    public long heatPerMb() {
        FluidInfo info = fuelInfo();
        if (info == null) return 0;
        double eff = pistonEfficiency();
        if (eff <= 0) return 0;
        // Old code casts the double to long (truncates), it does not round.
        return (long) (info.combustionEnergy() / 10_000D * eff);
    }

    @Nullable
    private FluidInfo fuelInfo() {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return null;
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? null : FluidTraits.get(key.getPath());
    }

    private static boolean isPistonSet(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getPath().startsWith("piston_set_");
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return tank.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(tank);
    }

    /**
     * Explicit port role (分析/215 S4): the old machines expose every tank on every port, so the
     * role follows the tank set — input-only tanks, output-only tanks, or a plain transceiver.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset,
                                       @org.jetbrains.annotations.Nullable Direction side) {
        return PortFluids.roleOf(fluidTanks());
    }

    /** Only the machine's own fluids join each port's graph (分析/215 S4). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new CombustionEngineMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putBoolean("isOn", isOn);
        tag.putInt("setting", setting);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        isOn = tag.getBoolean("isOn");
        setting = Math.max(0, Math.min(MAX_SETTING, tag.getInt("setting")));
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
        @Override public String name() { return "combustion_engine"; }
    }
}
