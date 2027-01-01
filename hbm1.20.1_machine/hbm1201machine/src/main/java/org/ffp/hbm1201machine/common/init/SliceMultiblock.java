package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.world.MultiblockHelper;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Places and removes the auto-placed slice part blocks of a sliced large machine. Cells are
 * authored master-local for {@code facing = SOUTH}; {@link #worldOffset} rotates them to the
 * machine's facing via the shared {@link MultiblockHelper#rotation} mapping (the same one the
 * blockstate y-rotation applies). Dismantling shares {@link MultiblockHelper#deformPositions}
 * with the player-assembled multiblock.
 */
public final class SliceMultiblock {

    /** Bounding-machine shapes are expensive to union per query; cache (machine,cell,facing). */
    private static final Map<String, Map<BlockPos, VoxelShape[]>> BOUNDING_SHAPES =
        new ConcurrentHashMap<>();

    private SliceMultiblock() {}

    /**
     * The collision shape of one cell of a sliced machine, in [0,1]^3 block-local coordinates rotated
     * to {@code facing}. Slice parts and the master's own origin cell both look their shape up here.
     * Resolution order: a hand-written {@code bounding} slice (flare/ore_slopper) → full cube if the
     * cell lies inside the {@code getDimensions()} rectangle → empty for a decorative (OBJ-only) cell.
     */
    public static VoxelShape cellShape(String name, BlockPos cell, Direction facing) {
        if (MachineBounding.isCellBounding(name) || MachineBounding.isWhole(name)) {
            // Bounding machine: the hand-written AABB slice replaces the full cube (old
            // useDetailedHitbox()). Whole-bounding machines (crucible/sawmill) are clipped into
            // each cell on demand, so their slice parts collide as the old floor/walls instead of
            // full cubes (F4: crucible parts).
            Map<BlockPos, VoxelShape[]> byCell =
                BOUNDING_SHAPES.computeIfAbsent(name, key -> new ConcurrentHashMap<>());
            VoxelShape[] shapes = byCell.computeIfAbsent(cell.immutable(),
                key -> new VoxelShape[6]);
            int index = facing.get3DDataValue();
            VoxelShape cached = shapes[index];
            if (cached == null) {
                List<double[]> boxes = MachineBounding.isCellBounding(name)
                    ? MachineBounding.cell(name, cell)
                    : clipWhole(MachineBounding.whole(name), cell);
                cached = boxes == null ? Shapes.empty() : ShapeRotations.rotateY(union(boxes), facing);
                shapes[index] = cached;
            }
            return cached;
        }
        return SliceManifests.isSolid(name, cell) ? Shapes.block() : Shapes.empty();
    }

    /**
     * Clips the master-local whole-machine AABB union into one cell, rebased to that cell's
     * {@code [0,1]^3}. Used for sliced machines that keep the old whole bounding (crucible).
     */
    private static List<double[]> clipWhole(@Nullable List<double[]> boxes, BlockPos cell) {
        if (boxes == null) return null;
        double cx = cell.getX(), cy = cell.getY(), cz = cell.getZ();
        List<double[]> out = new ArrayList<>(1);
        for (double[] b : boxes) {
            double minX = Math.max(b[0], cx), minY = Math.max(b[1], cy), minZ = Math.max(b[2], cz);
            double maxX = Math.min(b[3], cx + 1), maxY = Math.min(b[4], cy + 1),
                maxZ = Math.min(b[5], cz + 1);
            if (maxX <= minX || maxY <= minY || maxZ <= minZ) continue;
            out.add(new double[]{minX - cx, minY - cy, minZ - cz, maxX - cx, maxY - cy, maxZ - cz});
        }
        return out.isEmpty() ? null : List.copyOf(out);
    }

    /** Union of {@code {minX,minY,minZ,maxX,maxY,maxZ}} boxes into a single VoxelShape. */
    private static VoxelShape union(List<double[]> boxes) {
        if (boxes == null) return Shapes.empty(); // decorative cell: no bounding slice
        VoxelShape out = null;
        for (double[] b : boxes) {
            VoxelShape box = Shapes.box(b[0], b[1], b[2], b[3], b[4], b[5]);
            out = out == null ? box : Shapes.or(out, box);
        }
        return out == null ? Shapes.empty() : out;
    }

    /** Master-local SOUTH-frame cell -> facing-rotated world offset (y unchanged). */
    public static BlockPos worldOffset(BlockPos cell, Direction facing) {
        return new BlockPos(cell.getX(), 0, cell.getZ())
            .rotate(MultiblockHelper.rotation(facing)).offset(0, cell.getY(), 0);
    }

    /**
     * Result of one placement pass. {@code blocked} and {@code unloaded} are world positions, so
     * callers can report which cells prevented formation and retry after the chunk/obstruction is
     * resolved. Existing correct parts count as {@code present}, not {@code placed}.
     */
    public record PlacementResult(int placed, int present, List<BlockPos> blocked,
                                  List<BlockPos> unloaded) {
        public static final PlacementResult EMPTY = new PlacementResult(0, 0, List.of(), List.of());

        public boolean complete() { return blocked.isEmpty() && unloaded.isEmpty(); }

        public int missing() { return blocked.size() + unloaded.size(); }
    }

    /**
     * One bounded placement pass. Place at most {@code budget} cells (0 = no limit) starting at
     * {@code startIndex}; the caller resumes at {@link StepResult#nextIndex()} until
     * {@link StepResult#done()}. Large machines use this to spread hundreds of
     * {@code setBlock}/BE-creation operations over several server ticks.
     */
    public record StepResult(int placed, int present, List<BlockPos> blocked,
                             List<BlockPos> unloaded, int nextIndex, boolean done) {}

    public static StepResult placeStep(Level level, BlockPos master, Direction facing,
                                       List<BlockPos> cells, SlicedMachinePartBlock part,
                                       int startIndex, int budget) {
        if (level.isClientSide) {
            return new StepResult(0, 0, List.of(), List.of(), cells.size(), true);
        }
        int placed = 0, present = 0;
        List<BlockPos> blocked = new ArrayList<>();
        List<BlockPos> unloaded = new ArrayList<>();
        BlockState partState = part.defaultBlockState()
            .setValue(SlicedMachinePartBlock.FACING, facing);
        // Explicit-port machines only need neighbour updates on their port cells; setMaster()
        // nudges those after the offset exists. Portless machines <= 64 cells keep the legacy
        // "every shell cell conducts" behaviour (UPDATE_ALL). Larger portless machines attach at
        // the master only, so their shell cells need no neighbour update. This turns hundreds of
        // UPDATE_ALL calls into UPDATE_CLIENTS for the large cases.
        boolean explicitPorts = MachinePorts.has(part.machine());
        int flags = !explicitPorts && cells.size() <= SlicedMachinePartBlockEntity.LARGE_PORTLESS_LIMIT
            ? Block.UPDATE_ALL
            : Block.UPDATE_CLIENTS;
        int index = Math.max(0, Math.min(startIndex, cells.size()));
        int end = budget <= 0 ? cells.size() : Math.min(cells.size(), index + budget);
        while (index < end) {
            BlockPos cell = cells.get(index++);
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockPos pos = master.offset(worldOffset(cell, facing));
            if (!level.isLoaded(pos)) {
                unloaded.add(pos);
                continue;
            }
            BlockState current = level.getBlockState(pos);
            if (current.getBlock() == part) {
                if (level.getBlockEntity(pos) instanceof SlicedMachinePartBlockEntity be
                    && master.equals(be.getMasterPos()) && cell.equals(be.getOffset())) {
                    present++;
                } else {
                    blocked.add(pos); // another machine's shell cell; never steal it
                }
                continue;
            }
            if (!current.isAir() && !current.canBeReplaced()) {
                blocked.add(pos);
                continue;
            }
            if (level.setBlock(pos, partState, flags)) {
                if (level.getBlockEntity(pos) instanceof SlicedMachinePartBlockEntity be) {
                    be.setMaster(master, cell);
                }
                placed++;
            } else {
                blocked.add(pos);
            }
        }
        return new StepResult(placed, present, List.copyOf(blocked), List.copyOf(unloaded),
            index, index >= cells.size());
    }

    /**
     * Place the slice part blocks for every occupied cell except the origin (the master's own cell).
     * Replaceable blocks (grass/snow/water/...) are overwritten; hard blocks are left untouched and
     * reported as blocked. Cells in unloaded chunks are reported for a later chunk-load retry.
     */
    public static PlacementResult place(Level level, BlockPos master, Direction facing,
                                        List<BlockPos> cells, SlicedMachinePartBlock part) {
        if (level.isClientSide) return PlacementResult.EMPTY;
        int placed = 0, present = 0;
        List<BlockPos> blocked = new ArrayList<>();
        List<BlockPos> unloaded = new ArrayList<>();
        int index = 0;
        while (true) {
            StepResult step = placeStep(level, master, facing, cells, part, index, 0);
            placed += step.placed();
            present += step.present();
            blocked.addAll(step.blocked());
            unloaded.addAll(step.unloaded());
            index = step.nextIndex();
            if (step.done()) break;
        }
        return new PlacementResult(placed, present, List.copyOf(blocked), List.copyOf(unloaded));
    }

    /**
     * Dry-run check used by block placement: hard obstructions in already-loaded cells, ignoring
     * replaceable blocks and this machine's own existing parts. Unloaded cells are not counted
     * (placement is allowed; the chunk-load retry fills them).
     */
    public static List<BlockPos> blockedCells(Level level, BlockPos master, Direction facing,
                                              List<BlockPos> cells, Block part) {
        List<BlockPos> blocked = new ArrayList<>();
        for (BlockPos cell : cells) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockPos pos = master.offset(worldOffset(cell, facing));
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.canBeReplaced()) continue;
            if (state.getBlock() == part
                && level.getBlockEntity(pos) instanceof SlicedMachinePartBlockEntity be
                && master.equals(be.getMasterPos()) && cell.equals(be.getOffset())) {
                continue;
            }
            blocked.add(pos);
        }
        return List.copyOf(blocked);
    }

    /** Unlink + remove the slice parts (without dropping the structure items), skipping {@code skip}. */
    public static void deform(Level level, BlockPos master, Direction facing,
                              List<BlockPos> cells, SlicedMachinePartBlock part, BlockPos skip) {
        if (level.isClientSide) return;
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos cell : cells) {
            if (cell.equals(BlockPos.ZERO)) continue;
            positions.add(master.offset(worldOffset(cell, facing)));
        }
        MultiblockHelper.deformPositions(level, master, positions, part, skip);
    }
}
