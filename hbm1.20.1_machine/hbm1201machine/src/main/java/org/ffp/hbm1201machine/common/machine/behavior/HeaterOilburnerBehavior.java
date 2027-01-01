package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.HeaterOilburnerMenu;
import org.ffp.hbm1201resource.common.fluid.FluidData;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Liquid-fuel heater, ported from {@code TileEntityHeaterOilburner}: 16,000 mB heating-oil tank,
 * 100,000 TU buffer, setting 1-10 mB/t. Any fluid with a legacy flammable energy can burn; heat
 * per mB is {@code flammableEnergy / 1000}.
 */
public final class HeaterOilburnerBehavior implements MachineBehavior, IHeatSource {

    public static final String MACHINE = "heater_oilburner";
    public static final int TANK_CAPACITY = 16_000;
    public static final int MAX_HEAT = 100_000;
    public static final int SLOT_COUNT = 3;
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int FLUID_ID_SLOT = 2;

    private static final Map<String, Long> FLAMMABLE = buildFlammable();

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT_SLOT -> stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == FLUID_ID_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Container in (0), empty container out (1), identifier (2); output is take-only. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_SLOT, FLUID_ID_SLOT)
        .extractAllSides(OUTPUT_SLOT)
        .build();
    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int heat;
    private int setting = 1;
    private boolean on;
    private boolean dirty;

    public HeaterOilburnerBehavior() {
        Fluid heatingOil = fluid("heatingoil");
        if (heatingOil != null) tank.setFluid(heatingOil);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public int heat() { return heat; }
    public int setting() { return setting; }
    public boolean isOn() { return on; }

    public void toggle() {
        on = !on;
        dirty = true;
    }

    public void cycleSetting() {
        setting = setting >= 10 ? 1 : setting + 1;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        if (be.getLevel() == null || be.getLevel().isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        applyIdentifier();
        // Old FluidTank#loadTank(0, 1, slots); throttled to avoid per-tick capability lookups.
        if (be.getLevel().getGameTime() % 10 == 0) loadFromContainer();

        boolean burning = false;
        if (on && heat < MAX_HEAT) {
            Fluid fluid = tank.getFluid();
            long energy = fluid == null ? 0 : FLAMMABLE.getOrDefault(pathOf(fluid), 0L);
            if (energy > 0 && tank.getAmount() > 0) {
                int toBurn = Math.min(setting, tank.getAmount());
                tank.setAmount(tank.getAmount() - toBurn);
                heat = Math.min(MAX_HEAT, heat + (int) (energy / 1000L) * toBurn);
                // Old TileEntityHeaterOilburner: pollute(BURN, toBurn * 5) every 5 ticks.
                if (be.getLevel().getGameTime() % 5L == 0L) {
                    PollutionSystem.burnFluid(be.getLevel(), be.getBlockPos(), fluid,
                        toBurn * 5.0F);
                }
                burning = true;
            }
        }

        // Old shouldCool: burning stops decay; a full buffer also stops decay.
        if (!burning && heat < MAX_HEAT) {
            heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
        }
        be.setChanged();
    }

    /** Identifier changes clear the tank, matching old FluidTank#setType. */
    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && tank.getFluid() != selected) {
                tank.setAmount(0);
                tank.setFluid(selected);
                dirty = true;
            }
        }
    }

    /**
     * Drains one fluid container from slot 0 into the tank and moves the empty container to
     * slot 1. Mirrors old {@code FluidLoaderStandard}: the container fluid must match the
     * selected tank type and the tank must be pressure 0.
     */
    private void loadFromContainer() {
        if (tank.getPressure() != 0) return;
        ItemStack input = inventory.getStackInSlot(INPUT_SLOT);
        if (input.isEmpty()) return;

        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, tank, Integer.MAX_VALUE);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, OUTPUT_SLOT, preview.container())) {
            return; // output blocked; leave the input untouched
        }
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, tank, Integer.MAX_VALUE);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) ItemSlotUtil.insert(inventory, OUTPUT_SLOT, moved.container());
        input.shrink(1);
        inventory.setStackInSlot(INPUT_SLOT, input.isEmpty() ? ItemStack.EMPTY : input);
    }

    private static Map<String, Long> buildFlammable() {
        Map<String, Long> map = new HashMap<>();
        for (FluidInfo info : FluidData.ALL) {
            if (info.flammableEnergy() > 0) map.put(info.id(), info.flammableEnergy());
        }
        return map;
    }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private static String pathOf(Fluid fluid) {
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? "" : key.getPath();
    }

    @Override public int getHeatStored() { return heat; }
    @Override public void useUpHeat(int amount) { heat = Math.max(0, heat - amount); }
    @Override public IFluidHandler fluidHandler() { return tank; }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        // Input-only machine: OUTPUT/NONE expose nothing, INPUT/BOTH expose the tank.
        return portConfig.view(side, tank, null, tank);
    }

    @Override
    public FluidSideMode fluidSideMode(Direction side) {
        return portConfig.mode(side);
    }

    @Override
    public boolean setFluidSideMode(Direction side, FluidSideMode mode) {
        portConfig.set(side, mode);
        dirty = true;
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
        return portConfig.viewForPorts(worldDirs, side, tank, null, tank);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, MACHINE, offset), side,
            tank, null, tank);
    }

    @Override @Nullable public Fluid fluidType() { return tank.getFluid(); }

    @Override
    public List<Fluid> fluidTypes() {
        return FluidIds.sourceFluids();
    }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(tank);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new HeaterOilburnerMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putInt("heat", heat);
        tag.putInt("setting", setting);
        tag.putBoolean("on", on);
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        heat = Math.max(0, Math.min(MAX_HEAT, tag.getInt("heat")));
        setting = Math.max(1, Math.min(10, tag.getInt("setting")));
        on = tag.getBoolean("on");
        portConfig.load(tag);
    }
}
