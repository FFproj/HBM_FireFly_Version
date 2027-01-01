package com.fireflytech.core.api.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Player-assembled multiblock support. A machine whose model overhangs its block by more
 * than one cell cannot get that collision from a single {@code VoxelShape} (the collision
 * query only reaches one cell beyond an entity's AABB), so the player builds the footprint
 * out of real {@code MachinePartBlock} structure blocks. The master validates, links, and
 * dismantles those blocks; collision then comes from the blocks themselves and matches the
 * model exactly — no ghost blocks.
 *
 * <p>Footprints are authored in block-local coordinates for {@code facing = SOUTH} (front
 * toward +Z) after the (+0.5, 0, +0.5) anchor translation — i.e. the machine block itself
 * occupies [0,1]² and the model spans [minX,maxX]×[minZ,maxZ]. The helper rotates cell
 * offsets to match the model's y-rotation.
 */
public final class MultiblockHelper {

    /** Layers of structure blocks filled per footprint column (players jump ~1.25 blocks). */
    public static final int PART_HEIGHT = 2;

    private MultiblockHelper() {}

    /** Axis-aligned horizontal footprint, block-local, facing = SOUTH. */
    public record Footprint(double minX, double maxX, double minZ, double maxZ) {
        /** True when some side overhangs the master cell by more than one block. */
        public boolean isLarge() {
            return minX < -1.0 || maxX > 2.0 || minZ < -1.0 || maxZ > 2.0;
        }
    }

    public static boolean isLarge(Footprint footprint) {
        return footprint.isLarge();
    }

    /** SOUTH-frame cell/offset rotation for the machine's {@code facing} (matches the blockstate y-rotation). */
    public static Rotation rotation(Direction facing) {
        return switch (facing) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE; // SOUTH
        };
    }

    /** Cell offsets (facing-rotated) occupied by the footprint, excluding the master cell. */
    public static List<BlockPos> cells(Footprint footprint, Direction facing) {
        Rotation rotation = rotation(facing);

        List<BlockPos> cells = new ArrayList<>();
        // floor(min) .. ceil(max)-1: a vertex sitting exactly on the far boundary plane
        // must not claim the next cell (it only touches it, it does not occupy it).
        int minX = (int) Math.floor(footprint.minX());
        int maxX = (int) Math.ceil(footprint.maxX()) - 1;
        int minZ = (int) Math.floor(footprint.minZ());
        int maxZ = (int) Math.ceil(footprint.maxZ()) - 1;

        for (int dx = minX; dx <= maxX; dx++) {
            for (int dz = minZ; dz <= maxZ; dz++) {
                BlockPos rotated = new BlockPos(dx, 0, dz).rotate(rotation);
                for (int y = 0; y < PART_HEIGHT; y++) {
                    // Only the master cell itself is skipped; cells above the master (old
                    // getDimensions UP>0) are still dummy parts.
                    if (dx == 0 && dz == 0 && y == 0) continue;
                    cells.add(rotated.offset(0, y, 0));
                }
            }
        }
        return cells;
    }

    /** Positions in the footprint that lack a structure block (server side). */
    public static List<BlockPos> missingCells(Level level, BlockPos master, BlockState part,
                                              Footprint footprint, Direction facing) {
        List<BlockPos> missing = new ArrayList<>();
        for (BlockPos cell : cells(footprint, facing)) {
            BlockPos pos = master.offset(cell);
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(part.getBlock())) {
                missing.add(pos);
            }
        }
        return missing;
    }

    /** Link every structure block in the footprint to the master (server side). */
    public static void form(Level level, BlockPos master, Footprint footprint, Direction facing) {
        if (level.isClientSide) return;
        for (BlockPos cell : cells(footprint, facing)) {
            BlockPos pos = master.offset(cell);
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MachinePartBlockEntity part) {
                part.setMasterPos(master);
            }
        }
    }

    /** Unlink + remove structure blocks (dropping their items), skipping {@code skip}. */
    public static void deform(Level level, BlockPos master, BlockState part, Footprint footprint,
                              Direction facing, BlockPos skip) {
        if (level.isClientSide) return;
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos cell : cells(footprint, facing)) {
            positions.add(master.offset(cell));
        }
        deformPositions(level, master, positions, part.getBlock(), skip);
    }

    /**
     * Shared dismantle loop: unlink + remove every part block at {@code positions} (already in
     * world coordinates) **without dropping the structure item**. Breaking the master already
     * drops the machine's own item; structure blocks are auto-placed and should not litter the
     * ground (2026-10-25 user request). Works for both player-assembled parts and sliced parts —
     * the sliced part entity extends {@link MachinePartBlockEntity}, so the shared link contract
     * ({@code clearMasterPos}) applies to both.
     */
    public static void deformPositions(Level level, List<BlockPos> positions, Block partBlock, BlockPos skip) {
        deformPositions(level, null, positions, partBlock, skip);
    }

    /**
     * Owner-aware dismantle. {@code master == null} preserves the legacy "any linked part"
     * behaviour; a non-null master only removes parts that still point at it, so two machines
     * that overlap (or a shell cell shared with another machine type) cannot dismantle each
     * other's structure.
     */
    public static void deformPositions(Level level, @Nullable BlockPos master,
                                       List<BlockPos> positions, Block partBlock, BlockPos skip) {
        if (level.isClientSide) return;
        for (BlockPos pos : positions) {
            if (pos.equals(skip) || !level.isLoaded(pos)) continue;
            // An overlapping machine may have placed a different part block (or a player block)
            // in this cell; never clear/remove it on behalf of another machine.
            if (level.getBlockState(pos).getBlock() != partBlock) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MachinePartBlockEntity partBe) {
                if (master != null && !master.equals(partBe.getMasterPos())) continue;
                partBe.clearMasterPos(); // so the part's onRemove does not re-deform
                level.removeBlock(pos, false);
            }
        }
    }
}
