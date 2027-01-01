package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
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
import org.ffp.hbm1201machine.common.menu.LiquefactorMenu;
import org.ffp.hbm1201machine.common.recipe.LiquefactionRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Industrial liquefaction machine, ported from {@code TileEntityMachineLiquefactor}: 100,000 FE,
 * 250 FE/t base, 60 ticks per operation, one item input and a 24,000 mB output tank. Recipes are
 * data-driven ({@code hbm1201machine:liquefaction}).
 *
 * <p>Migrated onto {@link ProcessingMachineBehavior} (CMD-266): duration/usage come from
 * SPEED/POWER in {@link #canProcess}; the base loop owns energy and progress. Old behaviour
 * reset progress when power was lost or the tank could not accept the product, so both
 * {@code resetProgressOnNoEnergy} and the output check are enabled.
 */
public final class LiquefactorBehavior extends ProcessingMachineBehavior
    implements MachineRenderStateSource {

    public static final String MACHINE = "machine_liquefactor";
    public static final int SLOT_COUNT = 4;
    public static final int INPUT_SLOT = 0;
    public static final int BATTERY_SLOT = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final long MAX_POWER = 100_000L;
    public static final int USAGE_BASE = 250;
    public static final int PROCESS_TIME_BASE = 60;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT_SLOT -> true;
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case UPGRADE_A, UPGRADE_B -> stack.getItem() instanceof UpgradeItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BATTERY_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    // Old getAccessibleSlotsFromSide [0]: only the input is item-automatable (insert and extract).
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT_SLOT)
        .extractAllSides(INPUT_SLOT)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER,
        HbmFluidTank.Mode.OUTPUT);
    private final IFluidHandler both = new FluidSideView(tank, true, true);
    private final IFluidHandler fillOnly = new FluidSideView(tank, true, false);
    private final IFluidHandler drainOnly = new FluidSideView(tank, false, true);
    private final IFluidHandler none = new FluidSideView(tank, false, false);
    private final EnumMap<Direction, FluidSideMode> sides = new EnumMap<>(Direction.class);

    private int usage = USAGE_BASE;
    @Nullable
    private LiquefactionRecipe activeRecipe;
    private boolean dirty;

    public LiquefactorBehavior() {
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

        ItemStack input = inventory.getStackInSlot(INPUT_SLOT);
        LiquefactionRecipe recipe = LiquefactionRecipe.find(level, input);
        activeRecipe = recipe;
        return recipe != null;
    }

    @Override
    protected boolean canOutput(MachineHost host) {
        if (activeRecipe == null) return false;
        FluidStack output = activeRecipe.output();
        Fluid fluid = FluidIds.canonical(output.getFluid());
        Fluid current = tank.getFluid();
        if (current != null && current != fluid && !tank.isEmpty()) return false;
        return tank.getAmount() + output.getAmount() <= tank.getCapacity();
    }

    @Override
    protected void finishProcess(MachineHost host) {
        if (activeRecipe == null) return;
        FluidStack output = activeRecipe.output();
        tank.setFluid(FluidIds.canonical(output.getFluid()));
        tank.addInternal(output.getAmount());
        ItemStack input = inventory.getStackInSlot(INPUT_SLOT);
        input.shrink(1);
        inventory.setStackInSlot(INPUT_SLOT, input.isEmpty() ? ItemStack.EMPTY : input);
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
        super.serverTick(be);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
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

    // --- MachineRenderStateSource (future fluid/working animation) ---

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
        return fluidColor(tank.getFluid());
    }

    static int fluidColor(@Nullable Fluid fluid) {
        if (fluid == null) return 0xFFFFFF;
        if (fluid == net.minecraft.world.level.material.Fluids.WATER) return 0x3F76E4;
        if (fluid == net.minecraft.world.level.material.Fluids.LAVA) return 0xFF6A00;
        net.minecraftforge.fluids.FluidType type = fluid.getFluidType();
        if (type instanceof org.ffp.hbm1201resource.common.fluid.ResourceFluidType resource) {
            return resource.color() & 0xFFFFFF;
        }
        return 0xFFFFFF;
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
     * Explicit port role (分析/215 S2): the product tank is drain-only, so the machine's ports can
     * never receive fluid no matter what the per-face mode says (a face set to INPUT leaves the
     * port effectively OFF, because the tank refuses fill).
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        FluidPortRole tankRole = tank.getMode().asPortRole();
        if (side == null) return tankRole;
        return tankRole.intersect(fluidSideMode(side).asPortRole());
    }

    /** Only the product fluid joins the network; an empty/untyped tank registers nothing. */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return List.of();
        return List.of(fluid);
    }

    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new LiquefactorMenu(windowId, inv, (MachineBlockEntity) be);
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

    /** Reserved for menu display parity with other fluid machines. */
    public Map<Direction, FluidSideMode> sideModes() {
        return Map.copyOf(sides);
    }
}
