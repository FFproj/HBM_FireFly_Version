package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.world.MultiblockHelper;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.WoodBurnerMenu;
import org.ffp.hbm1201resource.common.fluid.FluidData;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wood burner, ported from {@code TileEntityMachineWoodBurner}: fuel slot 0, ash output 1, fluid
 * identifier 2, container in/out 3/4, battery 5; 100,000 FE buffer.
 *
 * <p>Solid mode: 100 FE/t while enabled and burning. Liquid mode (old {@code liquidBurn}) burns
 * up to 2 mB/t of any fluid with a legacy flammable energy; generation is
 * {@code energy × mB / 2000}, i.e. 110 FE/t for wood oil (110,000 TU per bucket). Mode is toggled
 * from the GUI, and the tank type is changed by the fluid identifier in slot 2.
 */
public final class WoodBurnerBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_wood_burner";
    public static final long CAPACITY = 100_000L;
    public static final int FE_PER_TICK = 100;
    public static final int SLOT_COUNT = 6;
    public static final int FUEL = 0;
    public static final int ASH_OUT = 1;
    public static final int FLUID_ID = 2;
    public static final int CONTAINER_IN = 3;
    public static final int CONTAINER_OUT = 4;
    public static final int BATTERY = 5;

    public static final int TANK_CAPACITY = 16_000;
    /** Old {@code toBurn = Math.min(tank.getFill(), 2)}. */
    private static final int LIQUID_PER_TICK = 2;

    private static final Map<String, Long> FLAMMABLE = buildFlammable();

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == FUEL) return fuelBurnTime(stack) > 0;
            if (slot == FLUID_ID) return stack.getItem() instanceof FluidIdentifierItem;
            if (slot == CONTAINER_IN) {
                return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
            }
            if (slot == BATTERY) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            return false;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY || slot == FLUID_ID ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided();

    /**
     * Old {@code TileEntityMachineWoodBurner#getAccessibleSlotsFromSide} exposed {@code [0,1]} on
     * every side: insert slot 0 (fuel), extract slot 1 (ash). The battery slot 5 was GUI-only.
     */
    private SidedItemHandler buildSided() {
        return SidedItemHandler.builder(inventory)
            .insertAllSides(FUEL)
            .extractAllSides(ASH_OUT)
            .build();
    }

    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, 1, HbmFluidTank.Mode.INPUT);
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int burnTime;
    private int maxBurnTime;
    private int ashLevel;
    private boolean on;
    private boolean liquidBurn;
    private boolean dirty;

    public WoodBurnerBehavior() {
        Fluid woodOil = ForgeRegistries.FLUIDS.getValue(
            new ResourceLocation("hbm1201resource", "woodoil"));
        tank.setFluid(woodOil);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank tank() {
        return tank;
    }

    public int burnTime() {
        return burnTime;
    }

    public int maxBurnTime() {
        return maxBurnTime;
    }

    public boolean isOn() {
        return on;
    }

    public boolean isLiquidBurn() {
        return liquidBurn;
    }

    public void toggle() {
        on = !on;
        dirty = true;
    }

    /** Old {@code receiveControl("switch")}: solid <-> liquid fuel mode. */
    public void toggleLiquid() {
        liquidBurn = !liquidBurn;
        dirty = true;
    }

    public static boolean isFuel(ItemStack stack) {
        return fuelBurnTime(stack) > 0;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        applyIdentifier();
        // Old FluidTank#loadTank(3, 4, slots); throttled like the other container machines.
        if (level.getGameTime() % 10 == 0) loadFromContainer();

        if (liquidBurn) {
            burnLiquid(be);
        } else {
            if (burnTime <= 0) tryConsumeFuel(be);

            boolean generated = false;
            if (on && burnTime > 0 && be.getEnergyStoredLong() < CAPACITY) {
                burnTime--;
                ashLevel++;
                be.addEnergyLong(FE_PER_TICK);
                generated = true;
                // Old solid-fuel branch: SOOT_PER_SECOND every second.
                if (level.getGameTime() % 20L == 0L) {
                    PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.04F);
                }
            }
            if (generated) be.setChanged();

            if (ashLevel >= 2_000) {
                ItemStack ash = inventory.getStackInSlot(ASH_OUT);
                Item ashItem = BuiltInRegistries.ITEM.get(
                    new net.minecraft.resources.ResourceLocation("hbm1201resource", "powder_ash_wood"));
                if (ash.isEmpty() || (ash.is(ashItem) && ash.getCount() < ash.getMaxStackSize())) {
                    if (ash.isEmpty()) inventory.setStackInSlot(ASH_OUT, new ItemStack(ashItem));
                    else ash.grow(1);
                    ashLevel -= 2_000;
                }
            }
        }

        chargeBattery(be);
    }

    /**
     * Old liquid branch: burn up to 2 mB/t of a flammable tank fluid while enabled and below the
     * buffer cap; {@code powerGen += heatEnergy × mB / 2000}.
     */
    private void burnLiquid(MachineHost be) {
        if (!on || be.getEnergyStoredLong() >= CAPACITY) return;
        Fluid fluid = tank.getFluid();
        long energy = fluid == null ? 0L : FLAMMABLE.getOrDefault(pathOf(fluid), 0L);
        if (energy <= 0 || tank.getAmount() <= 0) return;
        int toBurn = Math.min(LIQUID_PER_TICK, tank.getAmount());
        be.addEnergyLong(energy * toBurn / 2_000L);
        tank.setAmount(tank.getAmount() - toBurn);
        // Old liquid branch: SOOT_PER_SECOND * toBurn / 2 every second.
        Level level = be.getLevel();
        if (level != null && level.getGameTime() % 20L == 0L) {
            PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.04F * toBurn / 2.0F);
        }
        dirty = true;
    }

    /** Old {@code tank.setType(2, slots)}: the identifier changes (and empties) the tank type. */
    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID);
        if (identifier.isEmpty()) return;
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return;
        if (!item.hasExplicitFluid(identifier)) return;
        Fluid selected = FluidIds.canonical(item.selected(identifier));
        if (selected != null && tank.getFluid() != selected) {
            tank.setAmount(0);
            tank.setFluid(selected);
            dirty = true;
        }
    }

    /** Old {@code tank.loadTank(3, 4, slots)}: container in slot 3, empty container out slot 4. */
    private void loadFromContainer() {
        ItemStack input = inventory.getStackInSlot(CONTAINER_IN);
        if (input.isEmpty()) return;
        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, tank, Integer.MAX_VALUE);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, CONTAINER_OUT, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, tank, Integer.MAX_VALUE);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) ItemSlotUtil.insert(inventory, CONTAINER_OUT, moved.container());
        input.shrink(1);
        inventory.setStackInSlot(CONTAINER_IN, input.isEmpty() ? ItemStack.EMPTY : input);
    }

    private void tryConsumeFuel(MachineHost be) {
        ItemStack fuel = inventory.getStackInSlot(FUEL);
        int time = fuelBurnTime(fuel);
        if (time <= 0) return;
        maxBurnTime = burnTime = time;
        ItemStack remainder = fuel.getCount() <= 1
            ? fuel.getItem().getCraftingRemainingItem(fuel)
            : fuel.copyWithCount(fuel.getCount() - 1);
        inventory.setStackInSlot(FUEL, remainder == null ? ItemStack.EMPTY : remainder);
        be.setChanged();
    }

    /** Old burn module: logs ×4, wood ×2, otherwise vanilla burn time. */
    private static int fuelBurnTime(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int base = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        if (base <= 0) return 0;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (path.startsWith("log") || path.contains("_log")) return base * 4;
        if (path.contains("wood") || path.contains("planks")) return base * 2;
        return base;
    }

    private void chargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        long stored = be.getEnergyStoredLong();
        if (stored <= 0) return;
        if (MachineItemInteractions.chargeItem(be, stack, (int) Math.min(stored, 1_000L)) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
    }

    private static Map<String, Long> buildFlammable() {
        Map<String, Long> map = new HashMap<>();
        for (FluidInfo info : FluidData.ALL) {
            if (info.flammableEnergy() > 0) map.put(info.id(), info.flammableEnergy());
        }
        return map;
    }

    private static String pathOf(Fluid fluid) {
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? "" : key.getPath();
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tank;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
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

    @Override
    public @Nullable Fluid fluidType() {
        return tank.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        return FluidIds.sourceFluids();
    }

    private List<HbmFluidTank> fluidTanks() {
        return List.of(tank);
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public ItemStackHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new WoodBurnerMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putInt("burnTime", burnTime);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putInt("ashLevel", ashLevel);
        tag.putBoolean("on", on);
        tag.putBoolean("liquidBurn", liquidBurn);
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        burnTime = Math.max(0, tag.getInt("burnTime"));
        maxBurnTime = Math.max(0, tag.getInt("maxBurnTime"));
        ashLevel = Math.max(0, tag.getInt("ashLevel"));
        on = tag.getBoolean("on");
        liquidBurn = tag.getBoolean("liquidBurn");
        portConfig.load(tag);
    }
}
