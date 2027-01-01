package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import com.fireflytech.core.api.fluid.FluidPortRoleProvider;
import com.fireflytech.core.api.machine.MachineFaceAuthority;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.machine.MachineBehaviors;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortType;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.MachinePorts;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.SliceManifests;

/**
 * Single source of truth for "can a fluid pipe join this neighbour?" (分析/536 P0).
 *
 * <p>Both the blockstate connection mask and the block entity's topology registration call this
 * class, so a rendered joint and a registered node can no longer disagree. HBM machines are
 * face-authoritative: a pipe only joins a declared port cell on an allowed face, and only when
 * that face actually exposes a fluid capability (a port configured NONE exposes none).
 */
public final class FluidPipeConnectivity {

    private FluidPipeConnectivity() {
    }

    /**
     * True when the pipe at {@code pipePos} connects toward {@code direction}.
     *
     * @param direction direction from the pipe toward the neighbour
     */
    public static boolean canConnect(Level level, BlockPos pipePos, Direction direction) {
        // The pipe's own per-face toggle comes first: a closed side is not a joint even when the
        // neighbour exposes a fluid capability.
        if (level.getBlockEntity(pipePos)
            instanceof org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity pipe
            && !pipe.isSideOpen(direction)) {
            return false;
        }
        BlockPos neighbour = pipePos.relative(direction);
        if (!level.isLoaded(neighbour)) return false;
        BlockState neighbourState = level.getBlockState(neighbour);
        if (neighbourState.getBlock() instanceof FluidPipeBlock) {
            if (level.getBlockEntity(pipePos)
                instanceof org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity pipe
                && level.getBlockEntity(neighbour)
                instanceof org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity other) {
                // Both faces must be open: anchors close five sides, and a one-sided toggle
                // must not render a joint from the other pipe's side either.
                if (!other.isSideOpen(direction.getOpposite())) return false;
                return org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity
                    .filtersCompatible(pipe.filter(), other.filter());
            }
            return true;
        }

        // HBM machines only accept a pipe on a cell the old mod declared as a port. The capability
        // lives on the master, but the part at a port cell is the node that delegates it; other
        // shell cells (and a non-port master cell) are decoration and must not render a joint.
        if (neighbourState.getBlock() instanceof SlicedMachinePartBlock part) {
            if (!MachinePorts.has(part.machine())) return true; // legacy fallback: every shell cell
            if (!(level.getBlockEntity(neighbour) instanceof SlicedMachinePartBlockEntity be)
                || !be.isPort() || be.getOffset() == null) {
                return false;
            }
            Direction partFacing = neighbourState.hasProperty(SlicedMachinePartBlock.FACING)
                ? neighbourState.getValue(SlicedMachinePartBlock.FACING) : Direction.SOUTH;
            if (!MachinePortViews.allowsFace(part.machine(), be.getOffset(),
                MachinePortType.FLUID, direction.getOpposite(), partFacing)) {
                return false;
            }
            return be.getCapability(ForgeCapabilities.FLUID_HANDLER,
                direction.getOpposite()).isPresent();
        }

        if (neighbourState.getBlock() instanceof MachineBlock machine) {
            String name = machine.def().name();
            if (MachineBehaviors.fluidTypeOf(name) == null) return false;
            Direction sideTowardMachine = direction.getOpposite();
            if (SliceManifests.CELLS.containsKey(name)) {
                Direction facing = neighbourState.hasProperty(MachineBlock.FACING)
                    ? neighbourState.getValue(MachineBlock.FACING) : Direction.SOUTH;
                if (!MachinePortViews.allowsFace(name, BlockPos.ZERO,
                    MachinePortType.FLUID, sideTowardMachine, facing)) {
                    return false;
                }
            }
            BlockEntity be = level.getBlockEntity(neighbour);
            return be != null
                && be.getCapability(ForgeCapabilities.FLUID_HANDLER, sideTowardMachine).isPresent();
        }

        BlockEntity be = level.getBlockEntity(neighbour);
        return be != null && be.getCapability(ForgeCapabilities.FLUID_HANDLER,
            direction.getOpposite()).isPresent();
    }

    /**
     * True when {@code be} is a non-HBM block that should be registered as a foreign terminal by
     * the pipe. HBM machines, machine parts and pumps register their own topology nodes, so the
     * pipe must not create a second node for them.
     */
    public static boolean isForeignTerminal(BlockEntity be, Direction sideTowardPipe) {
        if (be == null) return false;
        if (be instanceof MachineHost
            || be instanceof MachineFaceAuthority
            || be instanceof FluidPortRoleProvider) {
            return false;
        }
        if (be.getCapability(ForgeCapabilities.FLUID_HANDLER, sideTowardPipe).isPresent()) {
            return true;
        }
        // Foreign blocks keep the legacy unsided fallback; HBM faces are authoritative.
        return be.getCapability(ForgeCapabilities.FLUID_HANDLER, null).isPresent();
    }
}
