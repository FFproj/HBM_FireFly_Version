package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.energy.SimpleEnergyStorage;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.blockentity.EnergyBlockEntity;
import com.fireflytech.core.common.capability.FluidStorageProvider;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.entity.EntityMissileCustom;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.item.ItemCustomMissile;
import org.ffp.hbm1201machine.common.item.ItemMissilePart;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.FuelType;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.PartSize;
import org.ffp.hbm1201machine.common.menu.LaunchTableMenu;
import org.ffp.hbm1201machine.common.missile.MissileItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityLaunchTable}: eight slots (missile, designator, two fluid-container pairs,
 * rocket fuel, battery), 100k FE, 100k solid fuel and two 100k mB tanks. M2b-2 implements the
 * resource layer: tank types follow the loaded fuselage ({@code updateTypes}), containers and
 * solid fuel load in the tick, and {@link #launch()} requires 75k FE plus the fuselage's fuel.
 * The designator/radar command path is M2b-3.
 */
public class LaunchTableBlockEntity extends EnergyBlockEntity
    implements MenuProvider, IRadarCommandReceiver {

    public static final int SLOT_COUNT = 8;
    public static final int SLOT_MISSILE = 0;
    public static final int SLOT_DESIGNATOR = 1;
    public static final int SLOT_FUEL_IN = 2;
    public static final int SLOT_OXIDIZER_IN = 3;
    public static final int SLOT_SOLID = 4;
    public static final int SLOT_BATTERY = 5;
    public static final int SLOT_FUEL_OUT = 6;
    public static final int SLOT_OXIDIZER_OUT = 7;

    public static final int MAX_POWER = 100_000;
    public static final int POWER_REQUIRED = 75_000;
    public static final int MAX_SOLID = 100_000;
    public static final int SOLID_PER_ITEM = 250;
    public static final int TANK_CAPACITY = 100_000;
    public static final int TANK_TIER = 2;

    /** Slot map of one launcher family; {@code solid < 0} means the launcher has no solid slot. */
    public record SlotLayout(int slots, int missile, int designator, int battery,
                             int fuelIn, int fuelOut, int oxidizerIn, int oxidizerOut,
                             int solid) {
    }

    /** Launch table / compact launcher: missile, designator, fuel pair, solid, battery. */
    public static final SlotLayout TABLE_SLOTS =
        new SlotLayout(8, 0, 1, 5, 2, 6, 3, 7, 4);

    private static final Fluid ETHANOL = FluidIds.byName("hbm1201resource:ethanol");
    private static final Fluid KEROSENE = FluidIds.byName("hbm1201resource:kerosene");
    private static final Fluid KEROSENE_REFORM =
        FluidIds.byName("hbm1201resource:kerosene_reform");
    private static final Fluid HYDROGEN = FluidIds.byName("hbm1201resource:hydrogen");
    private static final Fluid XENON = FluidIds.byName("hbm1201resource:xenon");
    private static final Fluid BALEFIRE = FluidIds.byName("hbm1201resource:balefire");
    private static final Fluid PEROXIDE = FluidIds.byName("hbm1201resource:peroxide");
    private static final Fluid OXYGEN = FluidIds.byName("hbm1201resource:oxygen");

    private final ItemStackHandler inventory;

    protected final SlotLayout slotLayout;

    /** Per-slot validation; the layout lets pads reuse the same handler with a different map. */
    protected boolean isItemValidForLauncher(int slot, ItemStack stack) {
        if (slot == slotLayout.missile()) return isMissileAllowedInSlot(stack);
        if (slot == slotLayout.designator()) {
            return stack.getItem() instanceof org.ffp.hbm1201machine.common.item.DesignatorItem;
        }
        if (slot == slotLayout.fuelIn() || slot == slotLayout.oxidizerIn()) {
            return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
        }
        if (slot == slotLayout.solid()) {
            return stack.is(MissileItems.ROCKET_FUEL.get());
        }
        if (slot == slotLayout.battery()) {
            return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
        }
        return false;
    }

    protected boolean isMissileAllowedInSlot(ItemStack stack) {
        return stack.getItem() instanceof ItemCustomMissile
            || stack.getItem() instanceof org.ffp.hbm1201machine.common.item.ItemMissile;
    }

    private final HbmFluidTank fuelTank;
    private final HbmFluidTank oxidizerTank;
    private final TankHandler tankHandler;
    private final FluidStorageProvider tankProvider;
    /** Compact launcher overrides these to 25k; the launch table keeps the old 100k. */
    private final int maxSolid;
    private final int tankCapacity;

    private int solid;
    private String visualWarhead = "";
    private String visualFuselage = "";
    private String visualStability = "";
    private String visualThruster = "";
    private PartSize padSize = PartSize.SIZE_10;

    /** Client-only preview data pushed by {@code MissileVisualPacket}. */
    public void setVisualParts(String warhead, String fuselage, String stability,
                               String thruster) {
        this.visualWarhead = warhead;
        this.visualFuselage = fuselage;
        this.visualStability = stability;
        this.visualThruster = thruster;
    }

    public String visualWarhead() {
        return visualWarhead;
    }

    public String visualFuselage() {
        return visualFuselage;
    }

    public String visualStability() {
        return visualStability;
    }

    public String visualThruster() {
        return visualThruster;
    }
    private int targetX;
    private int targetZ;

    public LaunchTableBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.LAUNCH_TABLE.get(), pos, state, MAX_SOLID, TANK_CAPACITY);
    }

    protected LaunchTableBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                     BlockPos pos, BlockState state, int maxSolid,
                                     int tankCapacity) {
        this(type, pos, state, maxSolid, tankCapacity, TABLE_SLOTS);
    }

    protected LaunchTableBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                     BlockPos pos, BlockState state, int maxSolid,
                                     int tankCapacity, SlotLayout layout) {
        super(type, pos, state, createStorage());
        this.maxSolid = maxSolid;
        this.tankCapacity = tankCapacity;
        this.slotLayout = layout;
        this.inventory = new ItemStackHandler(layout.slots()) {
            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return isItemValidForLauncher(slot, stack);
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncToClients();
            }
        };
        this.fuelTank = new HbmFluidTank(tankCapacity, TANK_TIER);
        this.oxidizerTank = new HbmFluidTank(tankCapacity, TANK_TIER);
        // Created after super: the dev verifier rejects a capturing inner-class allocation while
        // `this` is still uninitialized in a field initializer.
        this.tankHandler = new TankHandler();
        this.tankProvider = new FluidStorageProvider(tankHandler);
    }

    public int maxSolid() {
        return maxSolid;
    }

    public int tankCapacity() {
        return tankCapacity;
    }

    private static SimpleEnergyStorage createStorage() {
        // One launch removes 75k at once, so the extract limit must cover the whole buffer.
        return new SimpleEnergyStorage(MAX_POWER, 10_000, MAX_POWER);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  LaunchTableBlockEntity table) {
        table.tickPadState();
        table.updateTypes();
        table.loadTank(table.fuelTank, table.slotLayout.fuelIn(), table.slotLayout.fuelOut());
        table.loadTank(table.oxidizerTank, table.slotLayout.oxidizerIn(),
            table.slotLayout.oxidizerOut());
        table.loadSolidFuel();
        table.dischargeBattery();
        table.tickRedstone(level);
        if (level.getGameTime() % 20L == 0L) table.syncToClients();
    }

    /** Pad subclasses run their readiness/erector state machine here before resources. */
    protected void tickPadState() {
    }

    /** Called after a missile was spawned, so pads can reset their readiness state. */
    protected void onLaunched() {
    }

    /** Old launch table scans the 9x9 deck every 10 ticks; the compact launcher scans 3x3 every tick. */
    protected int redstoneRadius() {
        return 4;
    }

    protected int redstoneInterval() {
        return 10;
    }

    /** Old TE scanned the whole 9x9 deck for indirect power; throttled to every 10 ticks. */
    protected void tickRedstone(Level level) {
        int interval = redstoneInterval();
        if (interval > 1 && level.getGameTime() % interval != 0L) return;
        if (!canLaunch() || !hasDesignator()) return;
        int radius = redstoneRadius();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (level.hasNeighborSignal(worldPosition.offset(dx, 0, dz))) {
                    launchFromDesignator();
                    return;
                }
            }
        }
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank fuelTank() {
        return fuelTank;
    }

    public HbmFluidTank oxidizerTank() {
        return oxidizerTank;
    }

    public int solid() {
        return solid;
    }

    public PartSize padSize() {
        return padSize;
    }

    public void setPadSize(PartSize size) {
        if (size == null || size.ordinal() >= PartSize.values().length) return;
        if (size != PartSize.SIZE_10 && size != PartSize.SIZE_15 && size != PartSize.SIZE_20) {
            return;
        }
        if (this.padSize != size) {
            this.padSize = size;
            setChanged();
        }
    }

    public int targetX() {
        return targetX;
    }

    public int targetZ() {
        return targetZ;
    }

    public void setTarget(int x, int z) {
        this.targetX = x;
        this.targetZ = z;
        setChanged();
    }

    /**
     * The rendered platform is a 9x9 cross plus an 11-block tower, so the default single-block
     * box would cull the model as soon as the master leaves the frustum.
     */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(
            worldPosition.getX() - 5.0D, worldPosition.getY() - 1.0D,
            worldPosition.getZ() - 5.0D,
            worldPosition.getX() + 6.0D, worldPosition.getY() + 18.0D,
            worldPosition.getZ() + 6.0D);
    }

    // ------------------------------------------------------------------ resources

    /** Old {@code updateTypes()}: the tanks only exist while a missile is loaded. */
    protected void updateTypes() {
        // Pre-built hulls carry their own fuel grade; without this branch the launch table
        // left both tanks untyped and refused every fluid container for them.
        org.ffp.hbm1201machine.common.item.ItemMissile prebuilt = loadedPrebuilt();
        if (prebuilt != null) {
            updateTypesForPrebuilt(prebuilt);
            return;
        }
        ItemMissilePart fuselage = loadedFuselage();
        if (fuselage == null) return;
        FuelType type = (FuelType) fuselage.attributes[0];
        Fluid fuel = switch (type) {
            case KEROSENE -> KEROSENE;
            case HYDROGEN -> HYDROGEN;
            case XENON -> XENON;
            case BALEFIRE -> BALEFIRE;
            default -> null;
        };
        Fluid oxidizer = switch (type) {
            case KEROSENE, BALEFIRE -> PEROXIDE;
            case HYDROGEN -> OXYGEN;
            default -> null;
        };
        conform(fuelTank, fuel);
        conform(oxidizerTank, oxidizer);
    }

    /** Old {@code TileEntityLaunchPadBase.setFuel(ItemMissile)} for pre-built hulls. */
    private void updateTypesForPrebuilt(
        org.ffp.hbm1201machine.common.item.ItemMissile prebuilt) {
        Fluid fuel;
        Fluid oxidizer;
        switch (prebuilt.fuel) {
            case ETHANOL_PEROXIDE -> {
                fuel = ETHANOL;
                oxidizer = PEROXIDE;
            }
            case KEROSENE_PEROXIDE -> {
                fuel = KEROSENE;
                oxidizer = PEROXIDE;
            }
            case KEROSENE_LOXY -> {
                fuel = KEROSENE;
                oxidizer = OXYGEN;
            }
            case JETFUEL_LOXY -> {
                fuel = KEROSENE_REFORM;
                oxidizer = OXYGEN;
            }
            default -> {
                return;
            }
        }
        conform(fuelTank, fuel);
        conform(oxidizerTank, oxidizer);
    }

    /** Old {@code FluidTank.setTankType}: a type change voids the stored fluid. */
    protected void conform(HbmFluidTank tank, @Nullable Fluid fluid) {
        if (tank.getFluid() == fluid) return;
        if (tank.getAmount() > 0) tank.setAmount(0);
        tank.setFluid(fluid);
    }

    /** Old {@code FluidTank.loadTank(in, out, slots)} with the tank's required type enforced. */
    private void loadTank(HbmFluidTank tank, int inputSlot, int outputSlot) {
        ItemStack input = inventory.getStackInSlot(inputSlot);
        if (input.isEmpty() || tank.getFluid() == null) return;
        if (tank.getAmount() >= tank.getCapacity()) return;

        ItemStack probe = input.copyWithCount(1);
        IFluidHandlerItem container =
            probe.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        if (container == null) return;
        FluidStack content = container.getFluidInTank(0);
        if (content.isEmpty() || content.getFluid() != tank.getFluid()) return;

        MachineItemInteractions.ContainerTransfer transfer =
            MachineItemInteractions.fillTankFromContainer(input, tank,
                tank.getCapacity() - tank.getAmount());
        if (transfer.amount() <= 0) return;

        ItemStack remaining = input.copy();
        remaining.shrink(1);
        if (!remaining.isEmpty()) return;
        ItemStack out = inventory.getStackInSlot(outputSlot);
        if (out.isEmpty()) {
            inventory.setStackInSlot(inputSlot, ItemStack.EMPTY);
            inventory.setStackInSlot(outputSlot, transfer.container());
        } else if (ItemStack.isSameItemSameTags(out, transfer.container())
            && out.getCount() < out.getMaxStackSize()) {
            out.grow(1);
            inventory.setStackInSlot(inputSlot, ItemStack.EMPTY);
            inventory.setStackInSlot(outputSlot, out);
        }
    }

    private void loadSolidFuel() {
        if (slotLayout.solid() < 0) return;
        if (solid + SOLID_PER_ITEM > maxSolid) return;
        ItemStack stack = inventory.getStackInSlot(slotLayout.solid());
        if (stack.isEmpty() || !stack.is(MissileItems.ROCKET_FUEL.get())) return;
        inventory.extractItem(slotLayout.solid(), 1, false);
        solid += SOLID_PER_ITEM;
        setChanged();
    }

    private void dischargeBattery() {
        if (slotLayout.battery() < 0) return;
        if (getEnergyStored() >= MAX_POWER) return;
        ItemStack battery = inventory.getStackInSlot(slotLayout.battery());
        if (battery.isEmpty()) return;
        IEnergyStorage storage = battery.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (storage == null || !storage.canExtract()) return;
        int wanted = Math.min(MAX_POWER - getEnergyStored(), 10_000);
        int extracted = storage.extractEnergy(wanted, true);
        if (extracted <= 0) return;
        int accepted = energy == null ? 0 : energy.receiveEnergy(extracted, false);
        if (accepted > 0) {
            storage.extractEnergy(accepted, false);
            setChanged();
        }
    }

    // ------------------------------------------------------------------ launch

    @Nullable
    private ItemMissilePart loadedFuselage() {
        ItemStack stack = inventory.getStackInSlot(slotLayout.missile());
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemCustomMissile)) return null;
        return ItemCustomMissile.part(stack, ItemCustomMissile.FUSELAGE);
    }

    public boolean isMissileValid() {
        org.ffp.hbm1201machine.common.item.ItemMissile prebuilt = loadedPrebuilt();
        if (prebuilt != null) {
            // Pre-built hulls are self-contained and fit any launch table; the pad-size
            // buttons only describe the assembled-missile platform. Gating them on the
            // selected size made the slot frame stay red for most rockets in every mode.
            return prebuilt.launchable && acceptsPrebuilt(prebuilt);
        }
        ItemMissilePart fuselage = loadedFuselage();
        return fuselage != null && fuselage.top == padSize();
    }

    /** Launch table: pre-built hulls fit any platform. The compact launcher narrows this. */
    protected boolean acceptsPrebuilt(org.ffp.hbm1201machine.common.item.ItemMissile prebuilt) {
        return true;
    }

    /** Old launch-pad size mapping, still used by the compact launcher's fixed platform. */
    protected static PartSize padSizeForPrebuilt(
        org.ffp.hbm1201machine.common.item.ItemMissile missile) {
        return switch (missile.formFactor) {
            case ABM, MICRO -> PartSize.SIZE_10;
            case V2, STRONG -> PartSize.SIZE_15;
            case HUGE, ATLAS, OTHER -> PartSize.SIZE_20;
        };
    }

    @Nullable
    protected org.ffp.hbm1201machine.common.item.ItemMissile loadedPrebuilt() {
        ItemStack stack = inventory.getStackInSlot(slotLayout.missile());
        return stack.getItem() instanceof org.ffp.hbm1201machine.common.item.ItemMissile missile
            ? missile : null;
    }

    public boolean hasDesignator() {
        ItemStack stack = inventory.getStackInSlot(slotLayout.designator());
        return stack.getItem() instanceof org.ffp.hbm1201machine.common.item.DesignatorItem
            && org.ffp.hbm1201machine.common.item.DesignatorItem.isReady(stack);
    }

    /** Old {@code launchFromDesignator()}: read x/z out of the designator and fire. */
    public void launchFromDesignator() {
        ItemStack designator = inventory.getStackInSlot(slotLayout.designator());
        if (!org.ffp.hbm1201machine.common.item.DesignatorItem.isReady(designator)) return;
        CompoundTag tag = designator.getTag();
        if (tag == null) return;
        setTarget(tag.getInt(org.ffp.hbm1201machine.common.item.DesignatorItem.X),
            tag.getInt(org.ffp.hbm1201machine.common.item.DesignatorItem.Z));
        launch();
    }

    /** Old {@code liquidState()}: -1 = not liquid-fed, 0 = insufficient, 1 = ready. */
    public int liquidState() {
        ItemMissilePart fuselage = loadedFuselage();
        if (fuselage == null) return -1;
        return switch ((FuelType) fuselage.attributes[0]) {
            case KEROSENE, HYDROGEN, XENON, BALEFIRE ->
                fuelTank.getAmount() >= fuelRequired(fuselage) ? 1 : 0;
            default -> -1;
        };
    }

    /** Old {@code oxidizerState()}. */
    public int oxidizerState() {
        ItemMissilePart fuselage = loadedFuselage();
        if (fuselage == null) return -1;
        return switch ((FuelType) fuselage.attributes[0]) {
            case KEROSENE, HYDROGEN, BALEFIRE ->
                oxidizerTank.getAmount() >= fuelRequired(fuselage) ? 1 : 0;
            default -> -1;
        };
    }

    /** Old {@code solidState()}. */
    public int solidState() {
        ItemMissilePart fuselage = loadedFuselage();
        if (fuselage == null) return -1;
        if ((FuelType) fuselage.attributes[0] != FuelType.SOLID) return -1;
        return solid >= fuelRequired(fuselage) ? 1 : 0;
    }

    /** True when the loaded missile uses liquid propellant (for the GUI slot hint). */
    public boolean isLiquidFueled() {
        org.ffp.hbm1201machine.common.item.ItemMissile prebuilt = loadedPrebuilt();
        if (prebuilt != null) {
            return prebuilt.fuel != org.ffp.hbm1201machine.common.item.ItemMissile
                .MissileFuel.SOLID;
        }
        ItemMissilePart fuselage = loadedFuselage();
        return fuselage != null && (FuelType) fuselage.attributes[0] != FuelType.SOLID;
    }

    /** Old {@code canLaunch()}: 75k FE, a matching pad size and enough of the required fuel. */
    public boolean canLaunch() {
        org.ffp.hbm1201machine.common.item.ItemMissile prebuilt = loadedPrebuilt();
        if (prebuilt != null) {
            // Pre-assembled missiles are prefueled; only power (and a compact launcher's
            // size limit) gates them.
            return prebuilt.launchable && acceptsPrebuilt(prebuilt)
                && getEnergyStored() >= POWER_REQUIRED;
        }
        ItemMissilePart fuselage = loadedFuselage();
        if (fuselage == null || fuselage.top != padSize()) return false;
        if (getEnergyStored() < POWER_REQUIRED) return false;

        int fuel = fuelRequired(fuselage);
        FuelType type = (FuelType) fuselage.attributes[0];
        return switch (type) {
            case SOLID -> solid >= fuel;
            case KEROSENE, HYDROGEN, BALEFIRE ->
                fuelTank.getAmount() >= fuel && oxidizerTank.getAmount() >= fuel;
            case XENON -> fuelTank.getAmount() >= fuel;
            default -> false;
        };
    }

    private static int fuelRequired(ItemMissilePart fuselage) {
        return ((Float) fuselage.attributes[1]).intValue();
    }

    /** Old launch-pad radar command: fire at a map column (the old y was ignored). */
    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        if (!canLaunch()) return false;
        setTarget(x, z);
        return launch();
    }

    /** Old launch-pad radar command: fire at the clicked blip; ABM locks it instead of seeking. */
    @Override
    public boolean sendCommandEntity(Entity target) {
        if (target == null || !canLaunch()) return false;
        setTarget(Mth.floor(target.getX()), Mth.floor(target.getZ()));
        return launch(target);
    }

    /** Fires the loaded missile at the current target column. */
    public boolean launch() {
        return launch(null);
    }

    /** Fires the loaded missile; {@code tracking} becomes the ABM's radar lock when applicable. */
    public boolean launch(@Nullable Entity tracking) {
        if (level == null || level.isClientSide) return false;
        ItemStack stack = inventory.getStackInSlot(slotLayout.missile());
        ItemMissilePart fuselage = loadedFuselage();
        if (stack.isEmpty() || !canLaunch()) return false;

        org.ffp.hbm1201machine.common.item.ItemMissile prebuilt = loadedPrebuilt();
        if (prebuilt != null) {
            if (energy != null) energy.extractEnergy(POWER_REQUIRED, false);
            org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt missile =
                new org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt(
                    org.ffp.hbm1201machine.common.init.ModEntities.MISSILE_PREBUILT.get(), level);
            missile.launch(worldPosition.getX() + 0.5D, worldPosition.getY() + 2.5D,
                worldPosition.getZ() + 0.5D, targetX, targetZ, stack);
            // Old launch-pad sendCommandEntity set abm.tracking directly, bypassing the
            // proximity seeker's missile/stealth filters so a blip such as a player can be locked.
            if (tracking != null && missile.isAntiBallistic()) {
                missile.setTracking(tracking);
            }
            level.addFreshEntity(missile);
            org.ffp.hbm1201machine.common.missile.LaunchEffects.playTakeoff(level,
                worldPosition);
            inventory.extractItem(slotLayout.missile(), 1, false);
            onLaunched();
            setChanged();
            return true;
        }

        int fuel = fuelRequired(fuselage);
        switch ((FuelType) fuselage.attributes[0]) {
            case SOLID -> solid -= fuel;
            case KEROSENE, HYDROGEN, BALEFIRE -> {
                fuelTank.drainInternal(fuel, IFluidHandler.FluidAction.EXECUTE);
                oxidizerTank.drainInternal(fuel, IFluidHandler.FluidAction.EXECUTE);
            }
            case XENON -> fuelTank.drainInternal(fuel, IFluidHandler.FluidAction.EXECUTE);
            default -> {
            }
        }
        if (energy != null) energy.extractEnergy(POWER_REQUIRED, false);

        // Old launchTo(): chip inaccuracy × fin inaccuracy, rotated by a random yaw.
        ItemMissilePart chip = ItemCustomMissile.part(stack, ItemCustomMissile.CHIP);
        float accuracy = chip == null ? 0.0F : (Float) chip.attributes[0];
        ItemMissilePart fins = ItemCustomMissile.part(stack, ItemCustomMissile.STABILITY);
        float finFactor = fins == null ? 1.0F : (Float) fins.attributes[0];
        int shotX = targetX;
        int shotZ = targetZ;
        if (accuracy != 0.0F) {
            double dx = worldPosition.getX() - targetX;
            double dz = worldPosition.getZ() - targetZ;
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double rx = dx * Math.cos(angle) - dz * Math.sin(angle);
            double rz = dx * Math.sin(angle) + dz * Math.cos(angle);
            shotX += (int) (rx * accuracy * finFactor);
            shotZ += (int) (rz * accuracy * finFactor);
        }

        EntityMissileCustom missile = new EntityMissileCustom(
            ModEntities.MISSILE_CUSTOM.get(), level);
        // Spawn clear of the platform cells: the entity box is 1.5 tall, so +2.5 keeps its bottom
        // above the y+1 surface instead of immediately colliding with the table.
        missile.launch(worldPosition.getX() + 0.5D, worldPosition.getY() + 2.5D,
            worldPosition.getZ() + 0.5D, shotX, shotZ, stack);
        level.addFreshEntity(missile);
        org.ffp.hbm1201machine.common.missile.LaunchEffects.playTakeoff(level, worldPosition);
        inventory.extractItem(slotLayout.missile(), 1, false);
        onLaunched();
        setChanged();
        return true;
    }

    // ------------------------------------------------------------------ capability

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return tankProvider.getCapability(cap, side);
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        tankProvider.invalidate();
    }

    /** Two typed input tanks exposed as one fill-only handler (pipes connect through this). */
    private final class TankHandler implements IFluidHandler {

        private HbmFluidTank tank(int index) {
            return index == 0 ? fuelTank : oxidizerTank;
        }

        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int index) {
            return tank(index).getFluidInTank(0);
        }

        @Override
        public int getTankCapacity(int index) {
            return tankCapacity;
        }

        @Override
        public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            HbmFluidTank target = tank(index);
            return target.getFluid() != null && target.isFluidValid(0, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            if (fuelTank.getFluid() == resource.getFluid()) {
                return fuelTank.fill(resource, action);
            }
            if (oxidizerTank.getFluid() == resource.getFluid()) {
                return oxidizerTank.fill(resource, action);
            }
            return 0;
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    // ------------------------------------------------------------------ menu / nbt

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.launch_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new LaunchTableMenu(id, playerInventory, this);
    }

    public void syncToClients() {
        if (level == null || level.isClientSide) return;
        ItemStack missile = inventory.getStackInSlot(slotLayout.missile());
        CompoundTag tag = missile.isEmpty() ? null : missile.getTag();
        com.fireflytech.core.common.network.Network.CHANNEL.send(
            net.minecraftforge.network.PacketDistributor.ALL.noArg(),
            new org.ffp.hbm1201machine.common.network.MissileVisualPacket(worldPosition,
                tag == null ? "" : tag.getString(ItemCustomMissile.WARHEAD),
                tag == null ? "" : tag.getString(ItemCustomMissile.FUSELAGE),
                tag == null ? "" : tag.getString(ItemCustomMissile.STABILITY),
                tag == null ? "" : tag.getString(ItemCustomMissile.THRUSTER)));
        // Pre-built hulls are drawn from a synced copy: block-entity data packets are unreliable
        // for already-tracked players, which left the old missile standing on the pad.
        String prebuilt = "";
        if (!missile.isEmpty()
            && !(missile.getItem() instanceof ItemCustomMissile)) {
            net.minecraft.resources.ResourceLocation key =
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                    missile.getItem());
            if (key != null) prebuilt = key.toString();
        }
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            com.fireflytech.core.common.network.Network.sendToTracking(server,
                worldPosition,
                new org.ffp.hbm1201machine.common.network.LauncherMissilePacket(
                    worldPosition, prebuilt));
        }
    }

    /** Client-only: hull pushed by {@link LauncherMissilePacket}. */
    private ItemStack renderMissile = ItemStack.EMPTY;

    public ItemStack renderMissile() {
        return renderMissile;
    }

    public void setRenderMissile(ItemStack stack) {
        this.renderMissile = stack == null ? ItemStack.EMPTY : stack;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", inventory.serializeNBT());
        fuelTank.writeTo(tag, "fuel");
        oxidizerTank.writeTo(tag, "oxidizer");
        tag.putInt("solid", solid);
        tag.putInt("padSize", padSize.ordinal());
        tag.putInt("targetX", targetX);
        tag.putInt("targetZ", targetZ);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // M2b-1 saves carry a 1-slot handler; ItemStackHandler.deserializeNBT would shrink the
        // handler to that size, so force the current slot count before loading the items.
        CompoundTag savedInventory = tag.getCompound("inventory");
        savedInventory.putInt("Size", slotLayout.slots());
        inventory.deserializeNBT(savedInventory);
        fuelTank.readFrom(tag, "fuel");
        oxidizerTank.readFrom(tag, "oxidizer");
        solid = tag.getInt("solid");
        int ordinal = tag.getInt("padSize");
        padSize = ordinal >= 0 && ordinal < PartSize.values().length
            ? PartSize.values()[ordinal] : PartSize.SIZE_10;
        targetX = tag.getInt("targetX");
        targetZ = tag.getInt("targetZ");
    }
}
