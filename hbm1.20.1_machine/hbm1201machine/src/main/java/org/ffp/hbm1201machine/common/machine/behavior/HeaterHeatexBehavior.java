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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.fluid.InternalFluidHandler;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.world.MultiblockHelper;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.HeaterHeatexMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Heat exchanger, ported from {@code TileEntityHeaterHeatex}: hot coolant is cooled into regular
 * coolant (1:1, 300 TU per operation, 100% heat-exchanger efficiency), producing heat for
 * adjacent machines. The legacy coolable table is encoded below by fluid path.
 */
public final class HeaterHeatexBehavior implements MachineBehavior, IHeatSource {

    public static final String MACHINE = "heater_heatex";
    public static final int TANK_CAPACITY = 24_000;

    private static final Map<String, CoolInfo> COOLABLE = buildCoolable();

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof FluidIdentifierItem;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory).build();
    private final HbmFluidTank input = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output = new HbmFluidTank(null, TANK_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int heat;
    private int amountToCool = 24_000;
    private int tickDelay = 1;
    private boolean dirty;

    public HeaterHeatexBehavior() {
        Fluid hot = fluid("coolant_hot");
        Fluid cold = fluid("coolant");
        if (hot != null) input.setFluid(hot);
        if (cold != null) output.setFluid(cold);
    }

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank() { return output; }
    public int heat() { return heat; }
    public int amountToCool() { return amountToCool; }
    public int tickDelay() { return tickDelay; }

    public void cycleAmount() {
        amountToCool = switch (amountToCool) {
            case 1_000 -> 4_000;
            case 4_000 -> 12_000;
            case 12_000 -> 24_000;
            default -> 1_000;
        };
        dirty = true;
    }

    public void cycleDelay() {
        tickDelay = tickDelay >= 10 ? 1 : tickDelay == 1 ? 2 : tickDelay == 2 ? 5 : 10;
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
        heat = (int) (heat * 0.999D);
        int delay = Math.max(1, tickDelay);
        if (be.getLevel().getGameTime() % delay == 0) convert();
        be.setChanged();
    }

    /** Identifier changes clear both tanks, matching old FluidTank#setType / setupTanks. */
    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(0);
        if (identifier.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null && input.getFluid() != selected) {
                input.setAmount(0);
                output.setAmount(0);
                input.setFluid(selected);
                dirty = true;
            }
        }
    }

    private void convert() {
        Fluid inFluid = input.getFluid();
        if (inFluid == null) return;
        CoolInfo info = COOLABLE.get(pathOf(inFluid));
        if (info == null) return;
        Fluid outFluid = fluid(info.output);
        if (outFluid == null) return;
        if (output.getFluid() != outFluid && !output.isEmpty()) return;
        output.setFluid(outFluid);

        int inputOps = input.getAmount() / info.input;
        int outputOps = (output.getCapacity() - output.getAmount()) / info.outputAmount;
        int ops = Math.min(inputOps, Math.min(outputOps, amountToCool));
        if (ops <= 0) return;
        input.setAmount(input.getAmount() - info.input * ops);
        output.setAmount(output.getAmount() + info.outputAmount * ops);
        heat += (int) (info.heat * ops * info.efficiency);
    }

    /**
     * Old {@code FT_Coolable} entries whose {@code HEATEXCHANGER} efficiency is &gt; 0.
     * Steam yields only 50%; all other entries are 1:1 at full efficiency.
     */
    private static Map<String, CoolInfo> buildCoolable() {
        Map<String, CoolInfo> map = new HashMap<>();
        map.put("steam", new CoolInfo("spentsteam", 100, 1, 0.5D, 200));
        map.put("hotsteam", new CoolInfo("steam", 1, 10, 0.5D, 2));
        map.put("superhotsteam", new CoolInfo("hotsteam", 1, 10, 0.5D, 18));
        map.put("ultrahotsteam", new CoolInfo("superhotsteam", 1, 10, 0.5D, 120));
        map.put("coolant_hot", new CoolInfo("coolant", 1, 1, 1.0D, 300));
        map.put("hotoil", new CoolInfo("oil", 1, 1, 1.0D, 10));
        map.put("hotoil_ds", new CoolInfo("oil_ds", 1, 1, 1.0D, 10));
        map.put("hotcrackoil", new CoolInfo("crackoil", 1, 1, 1.0D, 10));
        map.put("hotcrackoil_ds", new CoolInfo("crackoil_ds", 1, 1, 1.0D, 10));
        map.put("perfluoromethyl_hot", new CoolInfo("perfluoromethyl", 1, 1, 1.0D, 300));
        map.put("mug_hot", new CoolInfo("mug", 1, 1, 1.0D, 400));
        map.put("blood_hot", new CoolInfo("blood", 1, 1, 1.0D, 500));
        map.put("heavywater_hot", new CoolInfo("heavywater", 1, 1, 1.0D, 300));
        map.put("sodium_hot", new CoolInfo("sodium", 1, 1, 1.0D, 400));
        map.put("lead_hot", new CoolInfo("lead", 1, 1, 1.0D, 680));
        map.put("thorium_salt_hot", new CoolInfo("thorium_salt_depleted", 1, 1, 1.0D, 400));
        return Map.copyOf(map);
    }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private static String pathOf(Fluid fluid) {
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? "" : key.getPath();
    }

    private record CoolInfo(String output, int input, int outputAmount, double efficiency, int heat) {}

    @Override public int getHeatStored() { return heat; }
    @Override public void useUpHeat(int amount) { heat = Math.max(0, heat - amount); }
    @Override public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return portConfig.view(side, input, output, tanks);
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
        return portConfig.viewForPorts(worldDirs, side, input, output, tanks);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, MACHINE, offset), side,
            input, output, tanks);
    }

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }

    @Override
    public List<Fluid> fluidTypes() {
        return FluidIds.sourceFluids();
    }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, output);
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
        return new HeaterHeatexMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "inputTank");
        output.writeTo(tag, "outputTank");
        tag.putInt("heat", heat);
        tag.putInt("amountToCool", amountToCool);
        tag.putInt("tickDelay", tickDelay);
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "inputTank");
        output.readFrom(tag, "outputTank");
        heat = Math.max(0, tag.getInt("heat"));
        amountToCool = Math.max(1, tag.getInt("amountToCool"));
        tickDelay = Math.max(1, tag.getInt("tickDelay"));
        portConfig.load(tag);
    }

    /** Two-tank view; input is receive-only, output is send-only. */
    private final class Tanks implements HbmFluidStorage, InternalFluidHandler {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : output.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return (tank == 0 ? input : output).isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) { return input.fill(resource, action); }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return output.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return output.drain(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return input.getPressure(); }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "heatex"; }

        @Override public int fillInternal(FluidStack resource, FluidAction action) {
            return input.fillInternal(resource, action);
        }
        @Override public FluidStack drainInternal(FluidStack resource, FluidAction action) {
            return output.drainInternal(resource, action);
        }
        @Override public FluidStack drainInternal(int maxDrain, FluidAction action) {
            return output.drainInternal(maxDrain, action);
        }
    }
}
