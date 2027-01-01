package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.OilWellMenu;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.ffp.hbm1201resource.common.init.ModBlocks;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shared oil-drill logic, ported from {@code TileEntityOilDrillBase}:
 * <ul>
 *   <li>7 slots: 0 battery, 1/2 oil container in/out, 3/4 gas container in/out, 5/6 upgrades;</li>
 *   <li>two 64,000 mB output tanks (oil, gas); empty containers in 1/3 are filled into 2/4;</li>
 *   <li>FE buffer from the machine definition; while it has power and tank space: every effective
 *       delay, scan 5 blocks below the master. A non-pipe block is either sucked (oil deposit DFS
 *       through {@code ore_oil_empty}) or drilled (replaced with {@code oil_pipe});</li>
 *   <li>upgrades SPEED/POWER/OVERDRIVE scale delay and consumption; AFTERBURN burns gas into FE
 *       ({@code level*10} mB -> {@code level*50} FE per tick).</li>
 * </ul>
 *
 * <p>Old {@code getMaxPower()}, tank sizes and per-deposit yields stay in the concrete subclasses.
 */
public abstract class OilDrillBehavior implements MachineBehavior, StatusLineProvider {

    public static final int BATTERY = 0;
    public static final int OIL_IN = 1;
    public static final int OIL_OUT = 2;
    public static final int GAS_IN = 3;
    public static final int GAS_OUT = 4;
    public static final int UPGRADE_0 = 5;
    public static final int UPGRADE_1 = 6;
    public static final int UPGRADE_2 = 7;
    public static final int SLOT_COUNT = 8;

    public static final int TANK_CAPACITY = 64_000;
    /**
     * Old {@code getDrillDepth()} is the minimum <em>world Y</em>, not a relative offset: the
     * well/pumpjack drill down to Y=5 (just above bedrock), the fracking tower overrides it to 0.
     * In 1.20 the bedrock layer is at the world minimum build height (-64), so the floor is
     * {@code minBuildHeight + 5} instead of the old absolute Y=5.
     */
    public static final int DEFAULT_DRILL_FLOOR_Y = 5;
    /** Old {@code suckRec} recursion limit. */
    private static final int MAX_TRACE_LAYER = 64;

    protected final HbmFluidTank oil =
        new HbmFluidTank(ResourceFluids.byId("oil"), TANK_CAPACITY, 1, HbmFluidTank.Mode.OUTPUT);
    protected final HbmFluidTank gas =
        new HbmFluidTank(ResourceFluids.byId("gas"), TANK_CAPACITY, 1, HbmFluidTank.Mode.OUTPUT);

    protected final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case OIL_IN, GAS_IN -> stack.getCapability(
                    ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case UPGRADE_0, UPGRADE_1, UPGRADE_2 -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    protected final SidedItemHandler sided = buildSided(inventory);

    protected int indicator;
    protected int speedLevel;
    protected int powerLevel;
    protected int overdriveLevel = 1;
    protected int afterburnLevel;
    protected boolean dirty;

    protected abstract int powerReq();

    protected abstract int delay();

    /** Called when a deposit is found; subclasses add fluids and optionally drain the deposit. */
    protected abstract void suck(Level level, BlockPos deposit);

    /** Old {@code onDrill(y)} hook; default no-op. */
    protected void onDrill(Level level, BlockPos pos) {
    }

    protected List<HbmFluidTank> fluidTanks() {
        return List.of(oil, gas);
    }

    @Override
    public List<Fluid> fluidTypes() {
        return List.of(ResourceFluids.byId("oil"), ResourceFluids.byId("gas"));
    }

    public HbmFluidTank oilTank() {
        return oil;
    }

    public HbmFluidTank gasTank() {
        return gas;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int indicator() {
        return indicator;
    }

    public int speedLevel() {
        return speedLevel;
    }

    public int powerLevel() {
        return powerLevel;
    }

    public int overdriveLevel() {
        return overdriveLevel;
    }

    public int afterburnLevel() {
        return afterburnLevel;
    }

    /** 2 for well/pumpjack, 3 once the fracking tower adds its fracksol tank. */
    public int tankCount() {
        return fluidTanks().size();
    }

    public int powerReqEff() {
        int req = powerReq();
        return (req + req / 4 * speedLevel - req / 4 * powerLevel) * overdriveLevel;
    }

    public int delayEff() {
        int base = delay();
        return Math.max((base - base / 4 * speedLevel + base / 10 * powerLevel) / overdriveLevel, 1);
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        updateUpgrades();
        burnGasForPower(be);
        dischargeBattery(be);
        transferContainers();

        int req = powerReqEff();
        boolean hasSpace = oil.getAmount() < oil.getCapacity()
            && gas.getAmount() < gas.getCapacity();
        if (be.getEnergyStoredLong() < req || !hasSpace) {
            indicator = 2;
            return;
        }

        be.extractEnergyLong(req);
        if (level.getGameTime() % delayEff() == 0) {
            drill(level, be.getBlockPos());
        }
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        String state = switch (indicator) {
            case 0 -> "§aDrilling";
            case 1 -> "§8No deposit";
            case 3 -> "§6No fracking fluid";
            default -> "§cBlocked / no space";
        };
        return List.of(
            "§7FE: §f" + be.getEnergyStoredLong() + " / " + be.getMaxEnergyStoredLong(),
            "§7Oil: §f" + oil.getAmount() + " / " + oil.getCapacity() + " mB",
            "§7Gas: §f" + gas.getAmount() + " / " + gas.getCapacity() + " mB",
            "§7State: " + state);
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (indicator == 3) return MachineStatusLine.of(MachineStatus.NO_FLUID);
        if (indicator == 1) return MachineStatusLine.of(MachineStatus.IDLE);
        if (indicator == 0) return MachineStatusLine.of(MachineStatus.WORKING);
        return MachineStatusLine.of(be.getEnergyStoredLong() < powerReqEff()
            ? MachineStatus.NO_ENERGY : MachineStatus.NO_OUTPUT_SPACE);
    }

    /** Old {@code getDrillDepth()}: lowest world Y to drill to, relative to the 1.20 bedrock. */
    protected int drillFloorY(Level level) {
        return level.getMinBuildHeight() + DEFAULT_DRILL_FLOOR_Y;
    }

    private void drill(Level level, BlockPos master) {
        indicator = 0;
        int floor = drillFloorY(level);
        for (int y = master.getY() - 1; y >= floor; y--) {
            BlockPos pos = new BlockPos(master.getX(), y, master.getZ());
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.OIL_PIPE.get())) continue;
            if (trySuck(level, pos)) return;
            if (tryDrill(level, pos)) return;
            indicator = 2;
            return;
        }
        // Reached the drill depth without hitting anything: old indicator 1.
        indicator = 1;
    }

    private boolean tryDrill(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock().getExplosionResistance() >= 1000.0F) return false;
        if (state.isAir()) return false;
        onDrill(level, pos);
        level.setBlockAndUpdate(pos, ModBlocks.OIL_PIPE.get().defaultBlockState());
        return true;
    }

    private boolean trySuck(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isDeposit(state) && !isEmptyDeposit(state)) return false;
        if (!canPump()) return true;
        Set<BlockPos> trace = new HashSet<>();
        return suckRec(level, pos, 0, trace);
    }

    private boolean suckRec(Level level, BlockPos pos, int layer, Set<BlockPos> trace) {
        if (layer > MAX_TRACE_LAYER || !trace.add(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (isDeposit(state)) {
            suck(level, pos);
            return true;
        }
        if (isEmptyDeposit(state)) {
            for (Direction dir : Direction.values()) {
                if (suckRec(level, pos.relative(dir), layer + 1, trace)) return true;
            }
        }
        return false;
    }

    /** Space for at least one deposit in both tanks (old {@code canPump}). */
    protected boolean canPump() {
        return oil.getAmount() < oil.getCapacity() && gas.getAmount() < gas.getCapacity();
    }

    protected static boolean isDeposit(BlockState state) {
        return state.is(ModBlocks.ORES.get("ore_oil").get())
            || state.is(ModBlocks.ORES.get("ore_bedrock_oil").get());
    }

    protected static boolean isEmptyDeposit(BlockState state) {
        return state.is(ModBlocks.ORES.get("ore_oil_empty").get());
    }

    private void updateUpgrades() {
        // MachineUpgrades ignores slots past the live handler size, so older 7-slot saves are safe.
        int[] slots = {UPGRADE_0, UPGRADE_1, UPGRADE_2};
        speedLevel = MachineUpgrades.level(inventory, slots, UpgradeType.SPEED);
        powerLevel = MachineUpgrades.level(inventory, slots, UpgradeType.POWER);
        overdriveLevel = 1 + MachineUpgrades.level(inventory, slots, UpgradeType.OVERDRIVE);
        afterburnLevel = MachineUpgrades.level(inventory, slots, UpgradeType.AFTERBURN);
    }

    private void burnGasForPower(MachineHost be) {
        if (afterburnLevel <= 0 || gas.getAmount() <= 0) return;
        int toBurn = Math.min(gas.getAmount(), afterburnLevel * 10);
        if (toBurn <= 0) return;
        gas.drainInternal(toBurn, FluidAction.EXECUTE);
        be.addEnergyLong((long) toBurn * 5L);
        dirty = true;
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY, stack);
        }
    }

    private void transferContainers() {
        fillContainer(OIL_IN, OIL_OUT, oil);
        fillContainer(GAS_IN, GAS_OUT, gas);
    }

    /** Old {@code FluidTank.unloadTank}: fill an empty container from the tank. */
    private void fillContainer(int inSlot, int outSlot, HbmFluidTank tank) {
        ItemStack input = inventory.getStackInSlot(inSlot);
        if (input.isEmpty() || tank.getAmount() <= 0) return;
        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewDrainTankToContainer(single, tank, 1_000);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, outSlot, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.drainTankToContainer(single, tank, 1_000);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) ItemSlotUtil.insert(inventory, outSlot, moved.container());
        input.shrink(1);
        inventory.setStackInSlot(inSlot, input.isEmpty() ? ItemStack.EMPTY : input);
        dirty = true;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new OilWellMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public @Nullable IFluidHandler fluidHandler() {
        // Built lazily: subclasses (fracking tower) add tanks after the base constructor.
        return FluidHandlers.of(fluidTanks());
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return FluidHandlers.of(fluidTanks());
    }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.OUTPUT;
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        oil.writeTo(tag, "oil");
        gas.writeTo(tag, "gas");
        tag.putInt("indicator", indicator);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        // Old pumpjack saves have Size:7 (before UPGRADE_2); ItemStackHandler#deserializeNBT
        // resizes to the tag, so restore the current slot count to keep slot 7 addressable.
        if (inventory.getSlots() != SLOT_COUNT) inventory.setSize(SLOT_COUNT);
        oil.readFrom(tag, "oil");
        gas.readFrom(tag, "gas");
        indicator = tag.getInt("indicator");
    }

    private static SidedItemHandler buildSided(ItemStackHandler inventory) {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) {
            builder.insert(side, BATTERY, OIL_IN, GAS_IN, UPGRADE_0, UPGRADE_1, UPGRADE_2);
            builder.extract(side, OIL_OUT, GAS_OUT);
        }
        return builder.build();
    }
}
