package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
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
import com.fireflytech.core.api.fluid.FluidSideView;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.LargeTurbineMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Large steam turbine, ported from {@code TileEntityMachineLargeTurbine}: 512,000 mB steam,
 * 10,240,000 mB spent steam, 100,000,000 FE. 100 mB steam -> 1 mB spent + 200 FE (turbine
 * efficiency 1.0), with the old 5%-per-tick flywheel decay and "at least 20%" cycle cap.
 */
public final class LargeTurbineBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_large_turbine";
    public static final int SLOT_COUNT = 7;
    public static final int CONTAINER_IN = 2;
    public static final int CONTAINER_OUT = 3;
    public static final int BATTERY_SLOT = 4;
    public static final int INPUT_CAPACITY = 512_000;
    public static final int OUTPUT_CAPACITY = 10_240_000;
    public static final int TANK_TIER = 3;
    public static final long MAX_POWER = 100_000_000L;
    public static final int STEAM_PER_OP = 100;
    public static final int SPENT_PER_OP = 1;
    public static final int FE_PER_OP = 200;
    /**
     * Steam inlet / spent-steam outlet cells for machines that dedicate their ports. These are
     * {@code machine_turbine}'s WEST and EAST flange cells (the old values {@code ±2,0,1} matched
     * no port table, which left that machine's fluid ports exposing nothing at all).
     */
    public static final BlockPos STEAM_PORT = new BlockPos(-1, 0, 1);
    public static final BlockPos SPENT_PORT = new BlockPos(1, 0, 1);

    /** One old {@code FT_Coolable} step: input mB -> output mB plus heat energy (FE). */
    public record SteamTier(@Nullable Fluid output, int inputMb, int outputMb, int fe) {}

    /**
     * Old fluid traits for the four steam tiers. The large turbine originally accepted any
     * {@code FT_Coolable}; this table covers the RBMK boiler chain.
     */
    public static @Nullable SteamTier tierFor(@Nullable Fluid fluid) {
        if (fluid == null) return null;
        ResourceLocation id = ForgeRegistries.FLUIDS.getKey(fluid);
        if (id == null) return null;
        return switch (id.getPath()) {
            case "steam" -> new SteamTier(fluid("spentsteam"), 100, 1, 200);
            case "hotsteam" -> new SteamTier(fluid("steam"), 1, 10, 2);
            case "superhotsteam" -> new SteamTier(fluid("hotsteam"), 1, 10, 18);
            case "ultrahotsteam" -> new SteamTier(fluid("superhotsteam"), 1, 10, 120);
            default -> null;
        };
    }

    /**
     * When true the fluid ports are physically dedicated: {@link #STEAM_PORT} only fills the
     * steam tank, {@link #SPENT_PORT} only drains the spent tank, everything else exposes no
     * fluid. When false the whole tank set is exposed on every port, which is what the old
     * turbine did (one typed network node per tank, replicated on every port cell).
     */
    private final boolean dedicatedPorts;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case CONTAINER_IN -> stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
                case BATTERY_SLOT -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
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

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(CONTAINER_IN, BATTERY_SLOT)
        .extractAllSides(CONTAINER_OUT, BATTERY_SLOT)
        .build();

    // Generic tanks: the old large turbine accepted any FT_Coolable steam tier and changed its
    // output type to match (steam -> spentsteam, hotsteam -> steam, ...).
    private final HbmFluidTank steam = new HbmFluidTank(null, INPUT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank spent = new HbmFluidTank(null, OUTPUT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();
    /** Fill-only steam view / drain-only spent view, used when {@link #dedicatedPorts} is set. */
    private final IFluidHandler steamInlet = new FluidSideView(steam, true, false);
    private final IFluidHandler spentOutlet = new FluidSideView(spent, false, true);

    private boolean running;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank steamTank() { return steam; }
    public HbmFluidTank spentTank() { return spent; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        transferContainer();
        dischargeBattery(be);

        // Old flywheel decay runs before generation.
        long stored = be.getEnergyStoredLong();
        if (stored > 0) {
            long decay = Math.max(1L, (long) (stored * 0.05D));
            be.extractEnergyLong(decay);
        }

        Fluid input = steam.getFluid();
        SteamTier tier = tierFor(input);
        if (tier == null || tier.output() == null) {
            running = false;
        } else {
            // Never mix two output tiers in one tank; wait for the old output to drain.
            if (spent.getAmount() > 0 && spent.getFluid() != tier.output()) {
                running = false;
            } else {
                if (spent.getFluid() != tier.output()) spent.setFluid(tier.output());
                int inputOps = steam.getAmount() / tier.inputMb();
                int outputOps = (spent.getCapacity() - spent.getAmount())
                    / Math.max(1, tier.outputMb());
                int cap = (int) Math.ceil(
                    steam.getAmount() / (double) tier.inputMb() / 5.0D);
                int ops = Math.min(inputOps, Math.min(outputOps, cap));
                running = ops > 0;
                if (ops > 0) {
                    steam.setAmount(steam.getAmount() - ops * tier.inputMb());
                    spent.addInternal(ops * tier.outputMb());
                    be.addEnergyLong((long) ops * tier.fe());
                    dirty = true;
                }
            }
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void transferContainer() {
        ItemStack input = inventory.getStackInSlot(CONTAINER_IN);
        if (input.isEmpty()) return;
        ItemStack single = input.copyWithCount(1);
        MachineItemInteractions.ContainerTransfer preview =
            MachineItemInteractions.previewFillTankFromContainer(single, steam, 1_000);
        if (!preview.moved()) return;
        if (!ItemSlotUtil.canInsert(inventory, CONTAINER_OUT, preview.container())) return;
        MachineItemInteractions.ContainerTransfer moved =
            MachineItemInteractions.fillTankFromContainer(single, steam, 1_000);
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

    public LargeTurbineBehavior() {
        this(false);
    }

    /** @param dedicatedPorts see {@link #dedicatedPorts}; false keeps the legacy shared handler. */
    public LargeTurbineBehavior(boolean dedicatedPorts) {
        this.dedicatedPorts = dedicatedPorts;
        steam.setFluid(fluid("steam"));
        spent.setFluid(fluid("spentsteam"));
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }

    /**
     * Dedicated-port machines expose one tank per port; the power port exposes no fluid at all.
     * Default (legacy) machines keep the whole tank set on every port.
     */
    @Override
    public @Nullable IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                                       @Nullable Direction side) {
        if (!dedicatedPorts) return fluidHandler(side);
        if (STEAM_PORT.equals(offset)) return steamInlet;
        if (SPENT_PORT.equals(offset)) return spentOutlet;
        return null;
    }
    @Override @Nullable public Fluid fluidType() { return steam.getFluid(); }
    @Override public List<Fluid> fluidTypes() {
        List<Fluid> types = new ArrayList<>(2);
        if (steam.getFluid() != null) types.add(steam.getFluid());
        if (spent.getFluid() != null && spent.getFluid() != steam.getFluid()) {
            types.add(spent.getFluid());
        }
        return types;
    }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(steam, spent);
    }

    /**
     * Explicit port role (分析/215 S4): a dedicated machine fills only on the steam port and drains
     * only on the spent port; the legacy turbine keeps the old transceiver behaviour on every port.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        if (dedicatedPorts) {
            if (STEAM_PORT.equals(offset)) return FluidPortRole.INPUT;
            if (SPENT_PORT.equals(offset)) return FluidPortRole.OUTPUT;
            return FluidPortRole.UNSPECIFIED;
        }
        return PortFluids.roleOf(fluidTanks());
    }

    /** Only the port's own tank joins its graph; an undeclared cell exposes nothing. */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }
    @Override public ItemStackHandler itemHandler() { return inventory; }
    @Override public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }
    @Override public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new LargeTurbineMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        steam.writeTo(tag, "steam");
        spent.writeTo(tag, "spent");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        steam.readFrom(tag, "steam");
        spent.readFrom(tag, "spent");
        if (steam.getFluid() == null) steam.setFluid(fluid("steam"));
        if (spent.getFluid() == null) spent.setFluid(fluid("spentsteam"));
    }

    @Override public boolean renderWorking() { return running; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return index == 0 ? steam.getFluidStack() : spent.getFluidStack();
        }
        @Override public int getTankCapacity(int index) {
            return index == 0 ? INPUT_CAPACITY : OUTPUT_CAPACITY;
        }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index == 0 && steam.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return steam.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return spent.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return spent.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "large_turbine"; }
    }
}
