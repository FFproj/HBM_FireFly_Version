package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Rotates a SOUTH-frame {@link VoxelShape} (in [0,1]^3) to a block's horizontal FACING, matching the
 * blockstate model y-rotation (south=0 / west=90 / north=180 / east=270, clockwise seen from above).
 * Collision and the targeting outline are both SOUTH-frame, so this keeps them aligned with the
 * rotated slice model.
 */
public final class ShapeRotations {

    private ShapeRotations() {}

    /** Rotate a SOUTH-frame shape to {@code facing} (SOUTH = identity); null/empty pass through. */
    public static VoxelShape rotateY(VoxelShape shape, Direction facing) {
        if (shape == null || shape.isEmpty()) return shape;
        int quarterTurns = switch (facing) {
            case WEST -> 1;   // CLOCKWISE_90
            case NORTH -> 2;  // CLOCKWISE_180
            case EAST -> 3;   // COUNTERCLOCKWISE_90
            default -> 0;     // SOUTH / UP / DOWN
        };
        if (quarterTurns == 0) return shape;
        // Voxelized GridShape (small machines): rotate the grid in O(voxels). Rotating the final
        // shape's AABBs and re-unioning via Shapes.or would be O(boxes × grid) per box and hung the
        // server during registration.
        if (shape instanceof GridShape g) return g.rotateY(quarterTurns);
        return rotate(shape, quarterTurns); // plain AABB / thin slab: a single box, Shapes.or is cheap
    }

    /** Rotate every AABB by {@code quarterTurns} clockwise around Y (block centre) and re-union them. */
    private static VoxelShape rotate(VoxelShape shape, int quarterTurns) {
        List<AABB> boxes = shape.toAabbs();
        VoxelShape out = null;
        for (AABB b : boxes) {
            double minX = b.minX, minY = b.minY, minZ = b.minZ;
            double maxX = b.maxX, maxY = b.maxY, maxZ = b.maxZ;
            double nMinX, nMinZ, nMaxX, nMaxZ;
            if (quarterTurns == 1) {         // (x,z) -> (1-z, x)
                nMinX = 1 - maxZ; nMaxX = 1 - minZ;
                nMinZ = minX;     nMaxZ = maxX;
            } else if (quarterTurns == 2) {  // (x,z) -> (1-x, 1-z)
                nMinX = 1 - maxX; nMaxX = 1 - minX;
                nMinZ = 1 - maxZ; nMaxZ = 1 - minZ;
            } else {                         // 3: (x,z) -> (z, 1-x)
                nMinX = minZ;     nMaxX = maxZ;
                nMinZ = 1 - maxX; nMaxZ = 1 - minX;
            }
            VoxelShape rb = Shapes.box(nMinX, minY, nMinZ, nMaxX, maxY, nMaxZ);
            out = out == null ? rb : Shapes.or(out, rb);
        }
        return out == null ? Shapes.empty() : out;
    }
}
