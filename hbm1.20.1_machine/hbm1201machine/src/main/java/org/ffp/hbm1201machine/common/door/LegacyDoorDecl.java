package org.ffp.hbm1201machine.common.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Old HBM {@code DoorDecl} data needed on both sides: old {@code getDimensions()} cell footprint
 * ({@code U,D,N,S,W,E}) and opening time. Geometry is authored in the old dir=EAST local frame
 * (x in [-N, S], z in [-E, W], y in [-D, U]); {@link #worldOffset} rotates it to the block's
 * horizontal facing with the same rotation the old renderer uses.
 */
public final class LegacyDoorDecl {

    public final String id;
    public final int[] dims;
    public final int timeToOpen;
    private final List<BlockPos> cells;

    private LegacyDoorDecl(String id, int up, int down, int north, int south, int west, int east,
                           int timeToOpen) {
        this.id = id;
        this.dims = new int[]{up, down, north, south, west, east};
        this.timeToOpen = timeToOpen;
        List<BlockPos> list = new ArrayList<>();
        for (int y = -down; y <= up; y++) {
            for (int x = -north; x <= south; x++) {
                for (int z = -east; z <= west; z++) {
                    list.add(new BlockPos(x, y, z));
                }
            }
        }
        this.cells = List.copyOf(list);
    }

    public List<BlockPos> cells() {
        return cells;
    }

    public BlockPos worldOffset(BlockPos cell, Direction facing) {
        int x = cell.getX();
        int z = cell.getZ();
        return switch (facing) {
            case EAST -> new BlockPos(x, cell.getY(), z);
            case SOUTH -> new BlockPos(-z, cell.getY(), x);
            case WEST -> new BlockPos(-x, cell.getY(), -z);
            case NORTH -> new BlockPos(z, cell.getY(), -x);
            default -> cell;
        };
    }

    /** Old RenderDoorGeneric outer GL rotation (degrees around +Y) for this facing. */
    public static float glAngle(Direction facing) {
        return switch (facing) {
            case EAST -> 0.0F;
            case SOUTH -> -90.0F;
            case WEST -> 180.0F;
            case NORTH -> 90.0F;
            default -> 0.0F;
        };
    }

    private static final Map<String, LegacyDoorDecl> ALL = build();

    public static LegacyDoorDecl get(String id) {
        return ALL.get(id);
    }

    private static Map<String, LegacyDoorDecl> build() {
        Map<String, LegacyDoorDecl> m = new LinkedHashMap<>();
        // id, U, D, N, S, W, E, timeToOpen (old DoorDecl values).
        add(m, "blast_door", 6, 0, 0, 0, 0, 0, 100);
        add(m, "sliding_blast_door", 3, 0, 0, 0, 3, 3, 24);
        add(m, "cargo_door", 2, 0, 0, 0, 1, 1, 60);
        add(m, "sliding_seal_door", 1, 0, 0, 0, 0, 0, 20);
        add(m, "vault_door", 4, 0, 0, 0, 2, 2, 120);
        add(m, "fire_door", 2, 0, 0, 0, 2, 1, 160);
        add(m, "transition_seal", 23, 0, 0, 0, 13, 12, 480);
        add(m, "secure_access_door", 4, 0, 0, 0, 2, 2, 120);
        add(m, "large_vehicle_door", 5, 0, 0, 0, 3, 3, 60);
        add(m, "qe_containment", 2, 0, 0, 0, 1, 1, 160);
        add(m, "qe_sliding_door", 1, 0, 0, 0, 1, 0, 10);
        add(m, "round_airlock_door", 3, 0, 0, 0, 2, 1, 60);
        add(m, "water_door", 2, 0, 0, 0, 1, 1, 60);
        add(m, "silo_hatch", 0, 0, 2, 2, 2, 2, 60);
        add(m, "silo_hatch_large", 0, 0, 3, 3, 3, 3, 60);
        return Map.copyOf(m);
    }

    private static void add(Map<String, LegacyDoorDecl> m, String id, int up, int down,
                            int north, int south, int west, int east, int time) {
        m.put(id, new LegacyDoorDecl(id, up, down, north, south, west, east, time));
    }
}
