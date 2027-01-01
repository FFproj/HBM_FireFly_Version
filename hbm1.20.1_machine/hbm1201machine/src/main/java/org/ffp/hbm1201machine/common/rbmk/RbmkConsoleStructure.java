package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Old dummyable console/crane-console volumes. Both old blocks are placed as one master block
 * plus invisible structure cells (the old {@code getDimensions()} + the model bounds):
 *
 * <pre>
 *   console       : 2 deep (front axis) x 4 tall x 5 wide — old {3,0,0,0,2,2} + west 1
 *   crane console : 2 deep (front axis) x 2 tall x 3 wide — old {1,0,0,0,1,1} + west 1
 * </pre>
 *
 * <p>Cells are authored for {@code facing = EAST} (the old model's +X front at y-rotation 0)
 * and rotated with the same yaw table the blockstate uses: EAST 0°, NORTH 90°, WEST 180°,
 * SOUTH 270°.</p>
 */
public final class RbmkConsoleStructure {

    /** Old {@code RBMKConsole} model volume: x 0..1, y 0..3, z -2..2. */
    public static final List<BlockPos> CONSOLE_CELLS = cells(2, 4, 5);
    /** Old {@code RBMKCraneConsole} model volume: x 0..1, y 0..1, z -1..1. */
    public static final List<BlockPos> CRANE_CELLS = cells(2, 2, 3);
    /** Old {@code RBMKAutoloader} rack: one column, nine cells tall. */
    public static final List<BlockPos> AUTOLOADER_CELLS = cells(1, 9, 1);

    /** Re-entry guard: deforming a structure removes its parts, which would call back. */
    private static final Set<BlockPos> DEFORMING = new HashSet<>();

    private RbmkConsoleStructure() {
    }

    private static List<BlockPos> cells(int sizeX, int sizeY, int sizeZ) {
        List<BlockPos> out = new ArrayList<>(sizeX * sizeY * sizeZ);
        int half = (sizeZ - 1) / 2;
        for (int x = 0; x < sizeX; x++) {
            for (int y = 0; y < sizeY; y++) {
                for (int z = -half; z <= half; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return out;
    }

    public static Rotation rotation(Direction facing) {
        return switch (facing) {
            case NORTH -> Rotation.COUNTERCLOCKWISE_90; // front +X -> north (-Z)
            case WEST -> Rotation.CLOCKWISE_180;
            case SOUTH -> Rotation.CLOCKWISE_90;        // front +X -> south (+Z)
            default -> Rotation.NONE;                   // EAST
        };
    }

    /**
     * World AABB covering the master plus every part cell for a facing.
     *
     * <p>{@code LevelRenderer} frustum-tests a block entity by the master's own 1x1x1 box, so a
     * 2x4x5 console disappears the moment its master leaves the screen. The console block
     * entities override {@code getRenderBoundingBox} with this.</p>
     */
    public static net.minecraft.world.phys.AABB bounds(BlockPos master, Direction facing,
                                                       List<BlockPos> cells) {
        int minX = master.getX();
        int minY = master.getY();
        int minZ = master.getZ();
        int maxX = minX;
        int maxY = minY;
        int maxZ = minZ;
        for (BlockPos cell : worldCells(master, facing, cells)) {
            minX = Math.min(minX, cell.getX());
            minY = Math.min(minY, cell.getY());
            minZ = Math.min(minZ, cell.getZ());
            maxX = Math.max(maxX, cell.getX());
            maxY = Math.max(maxY, cell.getY());
            maxZ = Math.max(maxZ, cell.getZ());
        }
        return new net.minecraft.world.phys.AABB(minX, minY, minZ,
            maxX + 1.0D, maxY + 1.0D, maxZ + 1.0D);
    }

    /** World positions of every part cell (excluding the master) for a facing. */
    public static List<BlockPos> worldCells(BlockPos master, Direction facing,
                                            List<BlockPos> cells) {
        Rotation rotation = rotation(facing);
        List<BlockPos> out = new ArrayList<>(cells.size());
        for (BlockPos cell : cells) {
            out.add(master.offset(cell.rotate(rotation)));
        }
        return out;
    }

    /** True when every part cell can be replaced by a structure cell. */
    public static boolean canPlace(Level level, BlockPos master, Direction facing,
                                   List<BlockPos> cells) {
        for (BlockPos pos : worldCells(master, facing, cells)) {
            if (!level.isLoaded(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Places one structure part in every cell and links it to {@code master}. */
    public static void place(Level level, BlockPos master, Direction facing,
                             List<BlockPos> cells, BlockState part) {
        if (level.isClientSide) return;
        for (BlockPos pos : worldCells(master, facing, cells)) {
            level.setBlock(pos, part, 3);
            if (level.getBlockEntity(pos) instanceof RbmkStructurePartBlockEntity be) {
                be.setMasterPos(master);
            }
        }
    }

    /** Removes every part cell and optionally the master, without dropping the parts. */
    public static void deform(Level level, BlockPos master, Direction facing,
                              List<BlockPos> cells, boolean removeMaster) {
        if (level.isClientSide || !DEFORMING.add(master)) return;
        try {
            Block part = org.ffp.hbm1201machine.common.init.ModBlocks.RBMK_STRUCTURE_PART.get();
            for (BlockPos pos : worldCells(master, facing, cells)) {
                if (level.getBlockState(pos).is(part)) {
                    level.removeBlock(pos, false);
                }
            }
            if (removeMaster) {
                level.removeBlock(master, false);
            }
        } finally {
            DEFORMING.remove(master);
        }
    }

    /** Deforms the structure and drops one console item at {@code dropPos}. */
    public static void deformAndDrop(Level level, BlockPos master, BlockPos dropPos,
                                     Direction facing, List<BlockPos> cells, Item item) {
        if (level.isClientSide || DEFORMING.contains(master)) return;
        deform(level, master, facing, cells, true);
        if (item != null) {
            Block.popResource(level, dropPos, new ItemStack(item));
        }
    }

    /** Reads the facing of a master block, defaulting to SOUTH. */
    public static Direction facingOf(BlockEntity be) {
        BlockState state = be.getBlockState();
        if (state.hasProperty(RbmkInstrumentBlock.FACING)) {
            return state.getValue(RbmkInstrumentBlock.FACING);
        }
        if (state.hasProperty(RbmkCraneConsoleBlock.FACING)) {
            return state.getValue(RbmkCraneConsoleBlock.FACING);
        }
        return Direction.SOUTH;
    }
}
