package org.ffp.hbm1201machine.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
/**
 * Keeps the player who placed a large sliced machine out of its collision volume. Machines such as
 * the big-ass tank (11x6x13) and the super computer (7x8x12) always overlap the player's cell when
 * placed from normal reach, so the shell used to close around the player and trap/suffocate them.
 * After a successful placement the occupied slice cells are checked against the player's bounding
 * box; if any intersect, the player is moved to the nearest free standing cell just outside the
 * footprint. Existing blocks outside the footprint are never replaced.
 */
public final class PlacementRelocation {

    private static final int MAX_RING = 12;
    private static final int[] Y_OFFSETS = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6, 7, -7, 8, -8};

    private PlacementRelocation() {}

    public static boolean relocateIfTrapped(ServerLevel level, @Nullable Player player,
                                            String machine, BlockPos master, Direction facing) {
        if (player == null || player.isSpectator()) return false;
        Set<BlockPos> occupied = occupiedCells(machine, master, facing);
        if (occupied.isEmpty()) return false;
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (BlockPos pos : occupied) {
            if (pos.getX() < minX) minX = pos.getX();
            if (pos.getX() > maxX) maxX = pos.getX();
            if (pos.getZ() < minZ) minZ = pos.getZ();
            if (pos.getZ() > maxZ) maxZ = pos.getZ();
            if (pos.getY() > maxY) maxY = pos.getY();
        }

        if (!intersectsAny(player.getBoundingBox(), occupied)) return false;

        BlockPos target = findOutsideTarget(level, player, minX, maxX, minZ, maxZ);
        if (target == null) {
            // Fallback: on top of the machine footprint (all shell cells are full cubes).
            for (int x = minX; x <= maxX && target == null; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    int y = maxY + 1;
                    if (isSafeStanding(level, player, x, y, z)) {
                        target = new BlockPos(x, y, z);
                        break;
                    }
                }
            }
        }
        if (target == null) return false;

        double tx = target.getX() + 0.5D;
        double ty = target.getY();
        double tz = target.getZ() + 0.5D;
        if (player instanceof FakePlayer) {
            player.setPos(tx, ty, tz);
        } else if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.teleportTo(tx, ty, tz);
        } else {
            player.setPos(tx, ty, tz);
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        if (!(player instanceof FakePlayer)) {
            player.displayClientMessage(
                Component.translatable("message.hbm1201machine.placement.relocated"), true);
        }
        return true;
    }

    /** True when the player's bounding box currently overlaps the planned shell cells. */
    public static boolean isInsideFootprint(Player player, String machine, BlockPos master,
                                            Direction facing) {
        Set<BlockPos> occupied = occupiedCells(machine, master, facing);
        return !occupied.isEmpty() && intersectsAny(player.getBoundingBox(), occupied);
    }

    private static Set<BlockPos> occupiedCells(String machine, BlockPos master, Direction facing) {
        List<BlockPos> localCells = MachinePortViews.placementCells(machine);
        if (localCells.isEmpty()) return Set.of();
        Set<BlockPos> occupied = new HashSet<>();
        occupied.add(master);
        for (BlockPos cell : localCells) {
            occupied.add(master.offset(SliceMultiblock.worldOffset(cell, facing)));
        }
        return occupied;
    }

    private static boolean intersectsAny(AABB playerBox, Set<BlockPos> occupied) {
        for (BlockPos pos : occupied) {
            if (playerBox.intersects(
                pos.getX() + 1.0E-4D, pos.getY() + 1.0E-4D, pos.getZ() + 1.0E-4D,
                pos.getX() + 1.0D - 1.0E-4D, pos.getY() + 1.0D - 1.0E-4D,
                pos.getZ() + 1.0D - 1.0E-4D)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static BlockPos findOutsideTarget(ServerLevel level, Player player,
                                              int minX, int maxX, int minZ, int maxZ) {
        Vec3 center = player.position();
        int baseY = player.blockPosition().getY();
        for (int ring = 1; ring <= MAX_RING; ring++) {
            List<int[]> perimeter = perimeter(minX - ring, maxX + ring, minZ - ring, maxZ + ring);
            perimeter.sort(Comparator.comparingDouble(xz -> {
                double dx = xz[0] + 0.5D - center.x;
                double dz = xz[1] + 0.5D - center.z;
                return dx * dx + dz * dz;
            }));
            for (int[] xz : perimeter) {
                int feetY = findFeetY(level, player, xz[0], xz[1], baseY);
                if (feetY != Integer.MIN_VALUE) return new BlockPos(xz[0], feetY, xz[1]);
            }
        }
        return null;
    }

    /** Cells on the boundary of the expanded rectangle (no duplicates at corners). */
    private static List<int[]> perimeter(int x0, int x1, int z0, int z1) {
        List<int[]> out = new ArrayList<>();
        for (int x = x0; x <= x1; x++) {
            out.add(new int[]{x, z0});
            if (z1 != z0) out.add(new int[]{x, z1});
        }
        for (int z = z0 + 1; z <= z1 - 1; z++) {
            out.add(new int[]{x0, z});
            if (x1 != x0) out.add(new int[]{x1, z});
        }
        return out;
    }

    private static int findFeetY(ServerLevel level, Player player, int x, int z, int baseY) {
        for (int offset : Y_OFFSETS) {
            int y = baseY + offset;
            if (isSafeStanding(level, player, x, y, z)) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isSafeStanding(ServerLevel level, Player player, int x, int y, int z) {
        if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight() - 2) return false;
        if (!level.isInWorldBounds(new BlockPos(x, y, z))) return false;
        BlockPos support = new BlockPos(x, y - 1, z);
        BlockState supportState = level.getBlockState(support);
        if (!supportState.isFaceSturdy(level, support, Direction.UP)) return false;
        double half = player.getBbWidth() / 2.0D;
        AABB box = new AABB(
            x + 0.5D - half, y, z + 0.5D - half,
            x + 0.5D + half, y + player.getBbHeight(), z + 0.5D + half);
        return level.noCollision(player, box);
    }
}
