package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.fluid.FluidSideView;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.capability.FluidStorageProvider;
import com.fireflytech.core.common.network.nodes.FluidNet;
import org.ffp.hbm1201machine.common.block.FlowControlPumpBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.FlowControlPumpMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * One half of the active fluid pump (分析/210).
 *
 * <p>The old HBM {@code FlowControlPump} was a single buffered valve. This port keeps its GUI
 * concepts (throughput, pressure layer, redstone disable) but splits the path into two blocks so
 * the input and output are <em>separate network terminals</em>: the network can never feed the
 * pump's own output back into its input, and each side can sit on a different pressure layer.
 * The output half owns the logic and moves fluid from the input half's tank every tick.
 */
public class FlowControlPumpBlockEntity extends BlockEntity
    implements MenuProvider, FluidPortRoleProvider {

    public static final int CAPACITY = 10_000;
    /** Throughput presets cycled by the GUI button (mB/t). */
    public static final int[] THROUGHPUTS = {0, 100, 1_000, 5_000, 10_000};

    private static final String TANK_TAG = "tank";
    private static final String THROUGHPUT_TAG = "throughput";

    private final FlowControlPumpBlock.Part part;
    private final PumpTank tank;
    private final IFluidHandler view;
    private final FluidStorageProvider provider;
    private boolean topologyNode;

    private int throughput = 100;
    private boolean working;
    private boolean powered;
    /** Guards the two-block teardown against re-entrant onRemove calls. */
    private boolean dismantling;

    public FlowControlPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLOW_CONTROL_PUMP.get(), pos, state);
        this.part = state.getValue(FlowControlPumpBlock.PART);
        // The tank itself is BOTH: the pump must be able to move fluid between the two halves with
        // the internal transfer calls. Direction is enforced by the per-half FluidSideView below,
        // which is the only handler exposed as a capability.
        this.tank = new PumpTank();
        this.tank.setTransferSpeed(throughput);
        this.view = new FluidSideView(tank, part == FlowControlPumpBlock.Part.INPUT,
            part == FlowControlPumpBlock.Part.OUTPUT);
        this.provider = new FluidStorageProvider(this::viewForSide);
    }

    // --- registration -------------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        if (level == null || level.isClientSide) return;
        unregisterNodes();
        // Both halves share the output half's owner: if the player loops both pipe runs back
        // together, 209's self-loop rule still stops the pump feeding its own input. One untyped
        // topology node replaces the old every-fluid registration (分析/536 P0).
        FluidPortRole role = part == FlowControlPumpBlock.Part.INPUT
            ? FluidPortRole.INPUT : FluidPortRole.OUTPUT;
        FluidNet.register(level.dimension(), worldPosition, false, nodeOwner(), role);
        topologyNode = true;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        unregisterNodes();
    }

    private void unregisterNodes() {
        if (level == null || level.isClientSide || !topologyNode) return;
        FluidNet.unregister(level.dimension(), worldPosition);
        topologyNode = false;
    }

    /** Canonical owner for both halves: the output half's position. */
    private BlockPos nodeOwner() {
        if (part == FlowControlPumpBlock.Part.OUTPUT) return worldPosition;
        Direction facing = getBlockState().getValue(FlowControlPumpBlock.FACING);
        return worldPosition.relative(facing);
    }

    // --- capability ---------------------------------------------------------------------------

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            LazyOptional<T> provided = provider.getCapability(cap, side);
            if (provided.isPresent()) return provided;
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        provider.invalidate();
    }

    /**
     * Only the outward end of each half is a fluid port; the faces touching the other half (and
     * the long sides) expose nothing, so pipes cannot attach to the middle of the pump.
     */
    @Nullable
    private IFluidHandler viewForSide(@Nullable Direction side) {
        if (side == null) return view;
        Direction outward = outwardFace();
        return side == outward ? view : null;
    }

    private Direction outwardFace() {
        Direction facing = getBlockState().getValue(FlowControlPumpBlock.FACING);
        return part == FlowControlPumpBlock.Part.INPUT ? facing.getOpposite() : facing;
    }

    @Override
    public FluidPortRole fluidPortRole(@Nullable Direction side) {
        return part == FlowControlPumpBlock.Part.INPUT
            ? FluidPortRole.INPUT : FluidPortRole.OUTPUT;
    }

    // --- tick / transfer ----------------------------------------------------------------------

    public static void tick(Level level, BlockPos pos, BlockState state,
                            FlowControlPumpBlockEntity be) {
        if (level.isClientSide || be.part != FlowControlPumpBlock.Part.OUTPUT) return;
        be.tickOutput();
    }

    private void tickOutput() {
        FlowControlPumpBlockEntity input = inputHalf();
        if (input != null) input.tank.setTransferSpeed(throughput);
        boolean poweredNow = level.hasNeighborSignal(worldPosition)
            || (input != null && level.hasNeighborSignal(input.worldPosition));
        boolean workingNow = false;

        if (!poweredNow && input != null) {
            PumpTank from = input.tank;
            int amount = Math.min(throughput,
                Math.min(from.getAmount(), tank.getCapacity() - tank.getAmount()));
            if (amount > 0) {
                Fluid incoming = from.getFluid();
                if (tank.isEmpty() && tank.getFluid() != null
                    && !FluidIds.isSame(tank.getFluid(), incoming)) {
                    tank.setFluid(null); // an empty generic tank may switch fluid
                }
                FluidStack pulled = from.drainInternal(amount, IFluidHandler.FluidAction.EXECUTE);
                if (!pulled.isEmpty()) {
                    int filled = tank.fillInternal(pulled, IFluidHandler.FluidAction.EXECUTE);
                    if (filled < pulled.getAmount()) {
                        from.fillInternal(new FluidStack(pulled.getFluid(),
                            pulled.getAmount() - filled), IFluidHandler.FluidAction.EXECUTE);
                    }
                    workingNow = filled > 0;
                }
            }
        }

        if (workingNow != working || poweredNow != powered) {
            working = workingNow;
            powered = poweredNow;
            setChanged();
        }
    }

    @Nullable
    private FlowControlPumpBlockEntity inputHalf() {
        if (level == null) return null;
        Direction facing = getBlockState().getValue(FlowControlPumpBlock.FACING);
        BlockPos inputPos = worldPosition.relative(facing.getOpposite());
        if (level.getBlockEntity(inputPos) instanceof FlowControlPumpBlockEntity be
            && be.part == FlowControlPumpBlock.Part.INPUT) {
            return be;
        }
        return null;
    }

    /** The output half that owns the logic/menu (the input half delegates to it). */
    @Nullable
    public FlowControlPumpBlockEntity logicHalf() {
        if (part == FlowControlPumpBlock.Part.OUTPUT) return this;
        if (level == null) return null;
        Direction facing = getBlockState().getValue(FlowControlPumpBlock.FACING);
        BlockPos outputPos = worldPosition.relative(facing);
        if (level.getBlockEntity(outputPos) instanceof FlowControlPumpBlockEntity be
            && be.part == FlowControlPumpBlock.Part.OUTPUT) {
            return be;
        }
        return null;
    }

    // --- GUI / config -------------------------------------------------------------------------

    public int throughput() { return throughput; }

    public void cycleThroughput() {
        int next = THROUGHPUTS[0];
        for (int i = 0; i < THROUGHPUTS.length; i++) {
            if (THROUGHPUTS[i] == throughput) {
                next = THROUGHPUTS[(i + 1) % THROUGHPUTS.length];
                break;
            }
        }
        setThroughput(next);
    }

    public void setThroughput(int value) {
        throughput = Math.max(0, Math.min(CAPACITY, value));
        tank.setTransferSpeed(throughput);
        if (part == FlowControlPumpBlock.Part.OUTPUT) {
            FlowControlPumpBlockEntity input = inputHalf();
            if (input != null) input.tank.setTransferSpeed(throughput);
        }
        setChanged();
    }

    public int inputPressure() {
        FlowControlPumpBlockEntity input = inputHalf();
        return input == null ? 0 : input.tank.getPressure();
    }

    public int outputPressure() { return tank.getPressure(); }

    /** Cycles the input tank's pressure layer; refuses while it still holds fluid. */
    public boolean cycleInputPressure(Player player) {
        FlowControlPumpBlockEntity input = inputHalf();
        if (input == null || input.tank.getAmount() > 0) {
            player.displayClientMessage(Component.translatable(
                "gui.hbm1201machine.flow_control_pump.empty_first"), true);
            return false;
        }
        input.tank.setPressure((input.tank.getPressure() + 1) % 6);
        input.setChanged();
        setChanged();
        return true;
    }

    /** Cycles the output tank's pressure layer; refuses while it still holds fluid. */
    public boolean cycleOutputPressure(Player player) {
        if (tank.getAmount() > 0) {
            player.displayClientMessage(Component.translatable(
                "gui.hbm1201machine.flow_control_pump.empty_first"), true);
            return false;
        }
        tank.setPressure((tank.getPressure() + 1) % 6);
        setChanged();
        return true;
    }

    public boolean working() { return working; }
    public boolean powered() { return powered; }
    public FlowControlPumpBlock.Part part() { return part; }

    public HbmFluidTank tank() { return tank; }

    @Nullable
    public HbmFluidTank inputTank() {
        FlowControlPumpBlockEntity input = inputHalf();
        return input == null ? null : input.tank;
    }

    public boolean isDismantling() { return dismantling; }

    public void beginDismantle() { dismantling = true; }

    // --- menu ---------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.hbm1201machine.flow_control_pump");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return part == FlowControlPumpBlock.Part.OUTPUT
            ? new FlowControlPumpMenu(containerId, inventory, this) : null;
    }

    // --- NBT ----------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tank.writeTo(tag, TANK_TAG);
        tag.putInt(THROUGHPUT_TAG, throughput);
        tag.putBoolean("working", working);
        tag.putBoolean("powered", powered);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tank.readFrom(tag, TANK_TAG);
        throughput = tag.contains(THROUGHPUT_TAG)
            ? Math.max(0, Math.min(CAPACITY, tag.getInt(THROUGHPUT_TAG))) : 100;
        tank.setTransferSpeed(throughput);
        working = tag.getBoolean("working");
        powered = tag.getBoolean("powered");
    }

    /** Tank with a configurable network transfer speed (throughput) instead of the tier table. */
    private static final class PumpTank extends HbmFluidTank {

        private int transferSpeed = 100;

        PumpTank() {
            super(null, CAPACITY, 1, HbmFluidTank.Mode.BOTH);
        }

        @Override
        public int getTransferSpeed() {
            return transferSpeed;
        }

        void setTransferSpeed(int value) {
            this.transferSpeed = Math.max(0, Math.min(CAPACITY, value));
        }
    }
}
