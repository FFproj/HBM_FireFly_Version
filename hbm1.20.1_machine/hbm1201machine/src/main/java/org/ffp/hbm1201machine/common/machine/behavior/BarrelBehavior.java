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
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineFaceConfig;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.BarrelMenu;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Generic fluid barrel, ported from {@code TileEntityBarrel}: 6 slots (identifier in/out,
 * container load in/out, container unload in/out) and four IO modes:
 * 0 = input only, 1 = input+output, 2 = output only, 3 = disabled.
 *
 * <p>The tank is generic (it adopts the first fluid); the identifier sets the type while empty.
 * Container slots move 1,000 mB per tick. Comparators/redstone, the antimatter explosion and
 * OpenComputers are not ported.
 */
public final class BarrelBehavior implements MachineBehavior, StatusLineProvider,
    com.fireflytech.core.api.render.MachineRenderStateSource {

    public static final int SLOT_COUNT = 6;
    public static final int IDENTIFIER_IN = 0;
    public static final int IDENTIFIER_OUT = 1;
    public static final int LOAD_IN = 2;
    public static final int LOAD_OUT = 3;
    public static final int UNLOAD_IN = 4;
    public static final int UNLOAD_OUT = 5;
    public static final int MODE_COUNT = 4;
    public static final int TRANSFER = 1_000;

    /** Capacities from the old {@code BlockFluidBarrel} constructors / subclasses. */
    public static final java.util.Map<String, Integer> CAPACITIES = java.util.Map.of(
        "barrel_plastic", 12_000,
        "barrel_corroded", 16_000,
        "barrel_iron", 16_000,
        "barrel_steel", 16_000,
        "barrel_tcalloy", 24_000,
        "barrel_antimatter", 16_000,
        "machine_bat9000", 2_048_000,
        "machine_bigasstank", 16_000_000,
        "machine_orbus", 512_000);

    private final String machine;
    private final HbmFluidTank tank;
    private final Tanks tanks = new Tanks();

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case IDENTIFIER_IN -> stack.getItem() instanceof FluidIdentifierItem;
                case LOAD_IN, UNLOAD_IN ->
                    stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == IDENTIFIER_IN ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(IDENTIFIER_IN, LOAD_IN, UNLOAD_IN)
        .extractAllSides(IDENTIFIER_OUT, LOAD_OUT, UNLOAD_OUT)
        .build();

    private int mode;
    private boolean dirty;
    private int lastAmount = -1;

    public BarrelBehavior(String machine) {
        this.machine = machine;
        this.tank = new HbmFluidTank(CAPACITIES.getOrDefault(machine, 16_000), 1);
    }

    public HbmFluidTank tank() { return tank; }
    public int mode() { return mode; }
    public String machine() { return machine; }

    // --- MachineRenderStateSource: drives the danger diamond (and the Orbus sphere) ---

    @Override public boolean renderWorking() { return false; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 1; }

    @Override
    public float renderFill() {
        return tank.getCapacity() <= 0 ? 0.0F
            : Math.min(1.0F, (float) tank.getAmount() / tank.getCapacity());
    }

    @Override
    public @Nullable ResourceLocation renderFluidType() {
        Fluid fluid = tank.getFluid();
        return fluid == null ? null : ForgeRegistries.FLUIDS.getKey(fluid);
    }

    @Override
    public int renderFluidColor() {
        return LiquefactorBehavior.fluidColor(tank.getFluid());
    }

    public void cycleMode() {
        mode = (mode + 1) % MODE_COUNT;
        dirty = true;
    }

    public void setMode(int value) {
        mode = Math.max(0, Math.min(MODE_COUNT - 1, value));
        dirty = true;
    }

    public boolean canReceive() {
        return mode == 0 || mode == 1;
    }

    public boolean canSend() {
        return mode == 1 || mode == 2;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        applyIdentifier();
        loadContainer();
        unloadContainer();
        int amount = tank.getAmount();
        if (amount != lastAmount) {
            lastAmount = amount;
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_IN);
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return;
        if (!item.hasExplicitFluid(identifier)) return;
        if (!tank.isEmpty()) return;
        Fluid selected = item.selected(identifier);
        if (selected != null && selected != tank.getFluid()) {
            tank.setFluid(selected);
            dirty = true;
        }
    }

    private void loadContainer() {
        if (!canReceive()) return;
        ItemStack input = inventory.getStackInSlot(LOAD_IN);
        if (input.isEmpty()) return;
        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, tank, TRANSFER);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, LOAD_OUT, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, tank, TRANSFER);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) ItemSlotUtil.insert(inventory, LOAD_OUT, moved.container());
        input.shrink(1);
        inventory.setStackInSlot(LOAD_IN, input.isEmpty() ? ItemStack.EMPTY : input);
        dirty = true;
    }

    private void unloadContainer() {
        if (!canSend() || tank.isEmpty()) return;
        ItemStack input = inventory.getStackInSlot(UNLOAD_IN);
        if (input.isEmpty()) return;
        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewDrainTankToContainer(single, tank, TRANSFER);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, UNLOAD_OUT, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.drainTankToContainer(single, tank, TRANSFER);
        if (!moved.moved()) return;
        if (!moved.container().isEmpty()) ItemSlotUtil.insert(inventory, UNLOAD_OUT, moved.container());
        input.shrink(1);
        inventory.setStackInSlot(UNLOAD_IN, input.isEmpty() ? ItemStack.EMPTY : input);
        dirty = true;
    }

    /** Global mode as the default for every face; runtime face config overrides it (P2b). */
    private FluidSideMode globalSideMode() {
        return switch (mode) {
            case 0 -> FluidSideMode.INPUT;
            case 1 -> FluidSideMode.BOTH;
            case 2 -> FluidSideMode.OUTPUT;
            default -> FluidSideMode.NONE;
        };
    }

    @Override
    public FluidSideMode fluidSideMode(Direction side) {
        return globalSideMode();
    }

    /**
     * Unsided access keeps the global mode (bucket/container interactions). Sided access hands out
     * the raw tank so {@link com.fireflytech.core.common.machine.AbstractMachineBlockEntity} can
     * apply the runtime face override first, then this global default.
     */
    @Override
    public IFluidHandler fluidHandler() {
        return viewFor(globalSideMode());
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        if (side == null) return viewFor(globalSideMode());
        return tanks;
    }

    private IFluidHandler viewFor(FluidSideMode mode) {
        return switch (mode) {
            case NONE -> FluidHandlers.both(null, null);
            case INPUT -> FluidHandlers.both(tanks, null);
            case OUTPUT -> FluidHandlers.both(null, tanks);
            case BOTH -> tanks;
        };
    }

    /**
     * Connection hint, not the stored fluid: an empty generic tank must still let pipes attach
     * (same convention as {@link FluidTankBehavior}). The IFluidHandler decides what enters.
     */
    @Override @Nullable public Fluid fluidType() {
        // Two separate returns instead of a ternary/local merge: the devmonitor frame computer
        // merges FlowingFluid + Fluid to Object at a join, which the verifier rejects with
        // "Bad return type" (VerifyError) for this method.
        Fluid stored = tank.getFluid();
        if (stored == null) return Fluids.WATER;
        return stored;
    }

    @Override
    public List<Fluid> fluidTypes() {
        // Generic storage: every fluid network may attach; fill/drain apply the IO mode.
        return FluidIds.sourceFluids();
    }

    /**
     * Dynamic port role (分析/215 S5): the barrel's IO mode decides direction — 0 input only,
     * 1 both ways, 2 output only (the old GUI modes). The tank composite enforces the same.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset,
                                       @Nullable Direction side) {
        if (side != null) {
            MachineFaceConfig config = be.faceConfig();
            if (config != null) {
                MachineIoMode configured =
                    config.mode(offset, side, MachineCapability.FLUID);
                if (configured != null) return configured.asFluidSideMode().asPortRole();
            }
        }
        return globalSideMode().asPortRole();
    }

    /** A typed barrel only joins its own fluid graph; an untyped one stays in every network. */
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
        return new BarrelMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty"
            : new FluidStack(fluid, 1).getDisplayName().getString();
        lines.add("§b§f" + name + ": " + tank.getAmount() + "/" + tank.getCapacity());
        lines.add("§7Mode: " + modeName(mode));
        lines.add("§7Slots: §fID / load / unload");
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        // Passive storage: no processing state.
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    public static String modeName(int mode) {
        return switch (mode) {
            case 0 -> "Input only";
            case 1 -> "Input + Output";
            case 2 -> "Output only";
            default -> "Disabled";
        };
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putInt("mode", mode);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        mode = Math.max(0, Math.min(MODE_COUNT - 1, tag.getInt("mode")));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int index) { return tank.getFluidStack(); }
        @Override public int getTankCapacity(int index) { return tank.getCapacity(); }
        // The tank is raw; the mode is applied by viewFor() on the unsided path and by the block
        // entity's per-face wrapper on sided capability queries (P2b).
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return tank.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return tank.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
        @Override public int getTier() { return 1; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return machine; }
    }
}
