package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.FluidSideView;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.api.machine.UpgradeType;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.machine.ProcessingMachineBehavior;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.SolidifierMenu;
import org.ffp.hbm1201machine.common.recipe.SolidificationRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;

/**
 * Industrial solidification machine, ported from {@code TileEntityMachineSolidifier}: 100,000 FE,
 * 250 FE/t base, 60 ticks per operation, a 24,000 mB input tank and one item output. Recipes are
 * data-driven ({@code hbm1201machine:solidification}).
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-266): duration/usage come from
 * SPEED/POWER in {@link #canProcess}; the base loop owns energy and progress. Old behaviour
 * reset progress on power loss, missing fluid or a blocked output, hence
 * {@code resetProgressOnNoEnergy=true} plus the {@link #canOutput} check.
 */
public final class SolidifierBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_solidifier";
    public static final int SLOT_COUNT = 5;
    public static final int OUTPUT_SLOT = 0;
    public static final int BATTERY_SLOT = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int FLUID_ID_SLOT = 4;
    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 100_000L;
    public static final int USAGE_BASE = 250;
    public static final int PROCESS_TIME_BASE = 60;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case OUTPUT_SLOT -> false;
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
                case FLUID_ID_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT || slot == FLUID_ID_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    // Old getAccessibleSlotsFromSide [0] + canExtractItem slot 0: only the output is automatable.
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .extractAllSides(OUTPUT_SLOT)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.INPUT);
    private final IFluidHandler both = new FluidSideView(tank, true, true);
    private final IFluidHandler fillOnly = new FluidSideView(tank, true, false);
    private final IFluidHandler drainOnly = new FluidSideView(tank, false, true);
    private final IFluidHandler none = new FluidSideView(tank, false, false);
    private final EnumMap<Direction, FluidSideMode> sides = new EnumMap<>(Direction.class);

    private int usage = USAGE_BASE;
    @Nullable
    private SolidificationRecipe activeRecipe;
    private boolean dirty;

    public SolidifierBehavior() {
        for (Direction side : Direction.values()) sides.put(side, FluidSideMode.BOTH);
        setDuration(PROCESS_TIME_BASE);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public int usage() { return usage; }

    public boolean isRunning() {
        return status() == MachineStatus.WORKING;
    }

    // --- ProcessingMachineBehavior hooks -----------------------------------------------------

    @Override
    protected int baseDuration(MachineHost host) {
        return PROCESS_TIME_BASE;
    }

    @Override
    protected double energyPerTick(MachineHost host) {
        return usage;
    }

    /** Old code reset progress when the buffer ran dry. */
    @Override
    protected boolean resetProgressOnNoEnergy(MachineHost host) {
        return true;
    }

    /** Old tile entity never reacted to redstone. */
    @Override
    protected boolean redstonePaused(MachineHost host) {
        return false;
    }

    @Override
    protected boolean canProcess(MachineHost host) {
        Level level = host.getLevel();
        if (level == null) return false;

        int speed = upgradeLevel("SPEED");
        int power = upgradeLevel("POWER");
        setDuration(PROCESS_TIME_BASE - (PROCESS_TIME_BASE / 4) * speed);
        usage = (USAGE_BASE + USAGE_BASE * speed) / (power + 1);

        SolidificationRecipe recipe = SolidificationRecipe.find(level, tank.getFluid());
        if (recipe == null || tank.getAmount() < recipe.inputAmount()) {
            activeRecipe = null;
            return false;
        }
        activeRecipe = recipe;
        return true;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        if (activeRecipe == null) return false;
        ItemStack result = activeRecipe.result();
        ItemStack existing = inventory.getStackInSlot(OUTPUT_SLOT);
        if (existing.isEmpty()) return true;
        return ItemStack.isSameItemSameTags(existing, result)
            && existing.getCount() + result.getCount() <= existing.getMaxStackSize();
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (activeRecipe == null) return;
        tank.setAmount(tank.getAmount() - activeRecipe.inputAmount());
        ItemStack result = activeRecipe.result().copy();
        ItemStack existing = inventory.getStackInSlot(OUTPUT_SLOT);
        if (existing.isEmpty()) {
            inventory.setStackInSlot(OUTPUT_SLOT, result);
        } else {
            existing.grow(result.getCount());
            inventory.setStackInSlot(OUTPUT_SLOT, existing);
        }
        activeRecipe = null;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        dischargeBattery(be);
        if (applyIdentifier() && be instanceof MachineBlockEntity machine) {
            // A retyped tank joins a different fluid graph: re-register the machine's port cells
            // (分析/215 S2 — the port fluids now follow the tank type).
            machine.refreshFluidNodes();
        }
        super.serverTick(be);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /**
     * Old {@code tank.setType(4, slots)}: the identifier selects the type only while empty.
     * Returns true when the type actually changed.
     */
    private boolean applyIdentifier() {
        if (!tank.isEmpty()) return false;
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.getItem() instanceof FluidIdentifierItem item
            && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && tank.getFluid() != selected) {
                tank.setFluid(selected);
                dirty = true;
                return true;
            }
        }
        return false;
    }

    private int upgradeLevel(String type) {
        UpgradeType upgradeType = UpgradeType.byName(type);
        if (upgradeType == null) return 0;
        return MachineUpgrades.level(inventory, new int[]{UPGRADE_A, UPGRADE_B}, upgradeType);
    }

    private void dischargeBattery(MachineHost be) {
        ItemStack stack = inventory.getStackInSlot(BATTERY_SLOT);
        if (stack.isEmpty()) return;
        if (MachineItemInteractions.dischargeItem(be, stack, 10_000) > 0) {
            inventory.setStackInSlot(BATTERY_SLOT, stack);
        }
    }

    @Override
    public boolean onFluidIdentifier(MachineHost be, ItemStack identifier, Player player) {
        if (!tank.isEmpty()) return false;
        if (identifier.getItem() instanceof FluidIdentifierItem item
            && item.hasExplicitFluid(identifier)) {
            tank.setFluid(FluidIds.canonical(item.selected(identifier)));
            dirty = true;
            return true;
        }
        return false;
    }

    // --- MachineRenderStateSource ---

    @Override public boolean renderWorking() { return status() == MachineStatus.WORKING; }
    @Override public int renderProgress() { return progress(); }
    @Override public int renderDuration() { return Math.max(1, duration()); }

    @Override
    public float renderFill() {
        return tank.getCapacity() <= 0 ? 0.0F
            : Math.min(1.0F, (float) tank.getAmount() / tank.getCapacity());
    }

    @Override
    public net.minecraft.resources.ResourceLocation renderFluidType() {
        Fluid fluid = tank.getFluid();
        return fluid == null ? null : net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid);
    }

    @Override
    public int renderFluidColor() {
        return LiquefactorBehavior.fluidColor(tank.getFluid());
    }

    // --- MachineBehavior ---

    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public IFluidHandler fluidHandler() { return both; }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return switch (sides.getOrDefault(side, FluidSideMode.BOTH)) {
            case NONE -> none;
            case INPUT -> fillOnly;
            case OUTPUT -> drainOnly;
            case BOTH -> both;
        };
    }

    @Override
    public FluidSideMode fluidSideMode(Direction side) {
        return sides.getOrDefault(side, FluidSideMode.BOTH);
    }

    @Override
    public boolean setFluidSideMode(Direction side, FluidSideMode mode) {
        sides.put(side, mode == null ? FluidSideMode.BOTH : mode);
        dirty = true;
        return true;
    }

    @Override @Nullable public Fluid fluidType() { return tank.getFluid(); }
    @Override public List<Fluid> fluidTypes() {
        Fluid fluid = tank.getFluid();
        return fluid == null ? List.of() : List.of(fluid);
    }

    /**
     * Explicit port role (分析/215 S2): the input tank is fill-only, so the machine's ports never
     * provide fluid; a face set to OUTPUT leaves the port effectively OFF (drain returns nothing).
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        FluidPortRole tankRole = tank.getMode().asPortRole();
        if (side == null) return tankRole;
        return tankRole.intersect(fluidSideMode(side).asPortRole());
    }

    /** Only the selected input fluid joins the network; an untyped tank registers nothing. */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return List.of();
        return List.of(fluid);
    }

    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new SolidifierMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        super.save(tag, be);
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        // Legacy root key kept for old saves and external tools.
        tag.putInt("progress", progress());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        if (tag.contains("processing")) {
            super.load(tag, be);
        } else {
            setProgress(Math.max(0, tag.getInt("progress")));
        }
    }
}
