package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201machine.common.init.MachineFootprints;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cached render bounds for a machine relative to its master block. The BER renders animated
 * groups that can extend far beyond the 1x1x1 block entity box; without this box the block entity
 * dispatcher frustum-culls the whole machine when the master cell leaves the screen.
 */
public final class MachineRenderBounds {

    private record Key(String machine, Direction facing) {}

    private static final Map<Key, AABB> CACHE = new ConcurrentHashMap<>();

    private MachineRenderBounds() {}

    public static AABB expanded(BlockPos master, String machine, Direction facing) {
        AABB relative = CACHE.computeIfAbsent(new Key(machine, facing),
            key -> compute(machine, facing));
        return relative.move(master.getX(), master.getY(), master.getZ());
    }

    private static AABB compute(String machine, Direction facing) {
        // The merged soyuz launcher OBJ reaches y=57.5 and z=10, while its cell manifest only
        // reaches y=47. Keep the BER box around the whole animated tower/support.
        if ("soyuz_launcher".equals(machine)) {
            return new AABB(-7.0D, -5.0D, -9.0D, 8.0D, 59.0D, 11.0D);
        }
        // Ground station: the dish reaches y=8.875 and spans 3x3 around the footprint centre, well
        // past the generic small-machine box (-2..3, y 0..4).
        if ("machine_satlink".equals(machine)) {
            return new AABB(-2.0D, 0.0D, -2.0D, 3.0D, 10.0D, 3.0D);
        }
        List<BlockPos> cells = SliceManifests.CELLS.get(machine);
        if (cells != null && !cells.isEmpty()) {
            int minX = Integer.MAX_VALUE;
            int minY = Integer.MAX_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int maxY = Integer.MIN_VALUE;
            int maxZ = Integer.MIN_VALUE;
            for (BlockPos cell : cells) {
                BlockPos off = SliceMultiblock.worldOffset(cell, facing);
                minX = Math.min(minX, off.getX());
                minY = Math.min(minY, off.getY());
                minZ = Math.min(minZ, off.getZ());
                maxX = Math.max(maxX, off.getX());
                maxY = Math.max(maxY, off.getY());
                maxZ = Math.max(maxZ, off.getZ());
            }
            return new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1).inflate(0.5D);
        }

        // Small/footprint-only machines: a conservative box is cheaper than a wrong frustum cull.
        if (MachineFootprints.footprint(machine) != null) {
            return new AABB(-2.0D, 0.0D, -2.0D, 3.0D, 4.0D, 3.0D);
        }
        return new AABB(-1.0D, 0.0D, -1.0D, 2.0D, 3.0D, 2.0D);
    }
}
