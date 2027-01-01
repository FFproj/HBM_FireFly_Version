package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.machine.AbstractMachineBlock;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code TileEntitySoyuzStruct}: validates the launch-pad structure and turns it into a
 * {@code soyuz_launcher} at {@code y+4}. The geometry is transcribed verbatim from the 1.0.27
 * source (13x2x13 component pad, two high platforms at y+38/y+51, four concrete legs and the
 * 46-block scaffold tower).
 */
public final class StructSoyuzCoreBehavior implements MachineBehavior {

    public static final String MACHINE = "struct_soyuz_core";
    private int age;

    @Override
    public void serverTick(MachineHost be) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (++age < 20) {
            return;
        }
        age = 0;
        BlockPos pos = be.getBlockPos();
        if (!isValid(level, pos)) {
            return;
        }

        clearLauncherCells(level, pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);

        Block launcher = ModBlocks.MACHINES.get("soyuz_launcher").get();
        BlockState state = launcher.defaultBlockState()
            .setValue(AbstractMachineBlock.FACING, Direction.EAST);
        level.setBlock(pos.above(4), state, 3);
    }

    private static boolean isValid(ServerLevel level, BlockPos pos) {
        Block component = org.ffp.hbm1201resource.common.init.ModBlocks.STRUCT_LAUNCHER.get();
        Block concrete = org.ffp.hbm1201resource.common.init.ModBlocks.CONCRETE.get();
        Block smooth = org.ffp.hbm1201resource.common.init.ModBlocks.CONCRETE_SMOOTH.get();
        Block scaffold = org.ffp.hbm1201resource.common.init.ModBlocks.STRUCT_SCAFFOLD.get();

        // --- launch pad component layer ------------------------------------------------
        for (int i = -6; i <= 6; i++)
            for (int j = 3; j <= 4; j++)
                for (int k = -6; k <= 6; k++)
                    if (!level.getBlockState(pos.offset(i, j, k)).is(component)) return false;
        for (int i = -1; i <= 1; i++)
            for (int j = 3; j <= 4; j++)
                for (int k = -8; k <= -7; k++)
                    if (!level.getBlockState(pos.offset(i, j, k)).is(component)) return false;
        for (int i = -2; i <= 2; i++)
            for (int j = 3; j <= 4; j++)
                for (int k = 7; k <= 9; k++)
                    if (!level.getBlockState(pos.offset(i, j, k)).is(component)) return false;
        for (int i = -2; i <= 2; i++)
            for (int k = 5; k <= 9; k++)
                if (!level.getBlockState(pos.offset(i, 51, k)).is(component)) return false;
        for (int i = -1; i <= 1; i++)
            for (int k = -8; k <= -6; k++)
                if (!level.getBlockState(pos.offset(i, 38, k)).is(component)) return false;

        // --- concrete legs ------------------------------------------------------------
        if (!checkConcrete(level, pos, 3, 6, 0, 2, 3, 6, concrete, smooth)) return false;
        if (!checkConcrete(level, pos, -6, -3, 0, 2, 3, 6, concrete, smooth)) return false;
        if (!checkConcrete(level, pos, -6, -3, 0, 2, -6, -3, concrete, smooth)) return false;
        if (!checkConcrete(level, pos, 3, 6, 0, 2, -6, -3, concrete, smooth)) return false;
        if (!checkConcrete(level, pos, -1, 1, 0, 2, -8, -6, concrete, smooth)) return false;
        if (!checkConcrete(level, pos, -2, 2, 0, 2, 5, 9, concrete, smooth)) return false;

        // --- scaffold tower -----------------------------------------------------------
        for (int i = -1; i <= 1; i++)
            for (int j = 5; j <= 50; j++)
                for (int k = 6; k <= 8; k++)
                    if (!level.getBlockState(pos.offset(i, j, k)).is(scaffold)) return false;
        for (int j = 5; j <= 37; j++)
            if (!level.getBlockState(pos.offset(0, j, -7)).is(scaffold)) return false;

        return true;
    }

    private static boolean checkConcrete(ServerLevel level, BlockPos pos,
            int x0, int x1, int y0, int y1, int z0, int z1, Block concrete, Block smooth) {
        for (int i = x0; i <= x1; i++)
            for (int j = y0; j <= y1; j++)
                for (int k = z0; k <= z1; k++) {
                    BlockState state = level.getBlockState(pos.offset(i, j, k));
                    if (!state.is(concrete) && !state.is(smooth)) return false;
                }
        return true;
    }

    /**
     * Clears every launcher part cell (the whole old launch-pad structure) so the master's
     * {@code onPlace} can auto-place the launcher parts without hard obstructions.
     */
    private static void clearLauncherCells(ServerLevel level, BlockPos pos) {
        BlockPos master = pos.above(4);
        java.util.List<BlockPos> cells =
            org.ffp.hbm1201machine.common.init.SliceManifests.CELLS.get("soyuz_launcher");
        if (cells == null) {
            return;
        }
        for (BlockPos cell : cells) {
            BlockPos world = master.offset(cell.rotate(
                com.fireflytech.core.api.world.MultiblockHelper.rotation(Direction.EAST)));
            level.setBlock(world, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    /** Legacy scaffold clear (kept for reference; replaced by {@link #clearLauncherCells}). */
    private static void clearScaffold(ServerLevel level, BlockPos pos) {
        for (int i = -2; i <= 2; i++)
            for (int k = 5; k <= 9; k++)
                level.setBlock(pos.offset(i, 51, k), Blocks.AIR.defaultBlockState(), 3);
        for (int i = -1; i <= 1; i++)
            for (int k = -8; k <= -6; k++)
                level.setBlock(pos.offset(i, 38, k), Blocks.AIR.defaultBlockState(), 3);
        for (int i = -2; i <= 2; i++)
            for (int j = 0; j <= 2; j++)
                for (int k = 5; k <= 9; k++)
                    level.setBlock(pos.offset(i, j, k), Blocks.AIR.defaultBlockState(), 3);
        for (int i = -1; i <= 1; i++)
            for (int j = 5; j <= 50; j++)
                for (int k = 6; k <= 8; k++)
                    level.setBlock(pos.offset(i, j, k), Blocks.AIR.defaultBlockState(), 3);
        for (int j = 5; j <= 37; j++)
            level.setBlock(pos.offset(0, j, -7), Blocks.AIR.defaultBlockState(), 3);
    }
}
