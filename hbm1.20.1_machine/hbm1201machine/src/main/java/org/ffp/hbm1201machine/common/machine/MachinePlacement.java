package org.ffp.hbm1201machine.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Placement anchor for sliced machines.
 *
 * <p>Most slices have their lowest cell at the master (y=0), so the vanilla placement position is
 * already the bottom layer. A few old machines (excavator y=-1, mining laser y=-3) have cells
 * below the core; placing them on the ground with the master at the clicked cell buries that
 * layer, so the block item raises the master by {@code -minY} and the lowest layer lands on the
 * clicked position. The client placement preview uses the same helper, so the outline matches
 * what is actually placed.
 */
public final class MachinePlacement {

    private static final Map<String, Integer> MIN_Y = new ConcurrentHashMap<>();
    private static final Map<String, Integer> MAX_Y = new ConcurrentHashMap<>();

    private MachinePlacement() {
    }

    /** Machine id for a first-party machine block item, or {@code null} for non-sliced blocks. */
    @Nullable
    public static String machineName(Block block) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
        if (key == null) return null;
        String path = key.getPath();
        return SliceManifests.CELLS.containsKey(path) ? path : null;
    }

    /** Lowest master-local slice cell Y (0 for single-layer / unknown machines). */
    public static int sliceMinY(String machine) {
        return MIN_Y.computeIfAbsent(machine, key -> {
            List<BlockPos> cells = SliceManifests.CELLS.get(key);
            if (cells == null || cells.isEmpty()) return 0;
            int min = Integer.MAX_VALUE;
            for (BlockPos cell : cells) {
                if (cell.getY() < min) min = cell.getY();
            }
            return min == Integer.MAX_VALUE ? 0 : min;
        });
    }

    /** Highest master-local slice cell Y (0 for single-layer / unknown machines). */
    public static int sliceMaxY(String machine) {
        return MAX_Y.computeIfAbsent(machine, key -> {
            List<BlockPos> cells = SliceManifests.CELLS.get(key);
            if (cells == null || cells.isEmpty()) return 0;
            int max = Integer.MIN_VALUE;
            for (BlockPos cell : cells) {
                if (cell.getY() > max) max = cell.getY();
            }
            return max == Integer.MIN_VALUE ? 0 : max;
        });
    }

    /**
     * Master position that anchors the slice to the clicked cell.
     *
     * <p>Placing against a ceiling (clicked face DOWN) makes the machine hang: the slice's
     * <b>highest</b> layer sits at the clicked cell (old-height-offset machines such as the
     * mining laser). Every other face makes it stand on the clicked cell: the slice's
     * <b>lowest</b> layer sits there (excavator, slopper, ...).
     */
    public static BlockPos masterPos(BlockPlaceContext context, String machine) {
        BlockPos clicked = context.getClickedPos();
        if (context.getClickedFace() == Direction.DOWN) {
            return clicked.offset(0, -sliceMaxY(machine), 0);
        }
        int minY = sliceMinY(machine);
        if (minY >= 0) return clicked;
        return clicked.offset(0, -minY, 0);
    }
}
