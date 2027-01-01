package org.ffp.hbm1201machine.common.init;

import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;

/**
 * An {@link ArrayVoxelShape} built straight from a filled {@link BitSetDiscreteVoxelShape} grid.
 *
 * <p>This is the only public-API way to build a large voxelized collision shape in O(voxels):
 * chaining {@link net.minecraft.world.phys.shapes.Shapes#or} eagerly calls
 * {@code joinUnoptimized(...).optimize()} per box, re-discretizing the whole accumulated grid every
 * step — O(boxes × grid) and seconds of registration time for a tall machine. Filling the grid once
 * and wrapping it here avoids that entirely.
 *
 * <p>{@code xs/ys/zs} are boundary coordinates (length {@code size + 1}); voxel {@code i} spans
 * {@code [xs[i], xs[i+1])}. See {@link #coords(int, int, int)}.
 *
 * <p>{@link #rotateY(int)} does the same in O(voxels) for the blockstate model y-rotation, so a
 * SOUTH-frame grid can be turned to any horizontal facing without ever touching {@code Shapes.or}.
 */
public final class GridShape extends ArrayVoxelShape {

    private final BitSetDiscreteVoxelShape grid;
    private final int res;          // voxels per block
    private final int ox, oy, oz;   // full-block voxel index of grid voxel [0,0,0]
    private final int nx, ny, nz;   // grid size (voxels)

    public GridShape(BitSetDiscreteVoxelShape grid, double[] xs, double[] ys, double[] zs) {
        super(grid, xs, ys, zs);
        this.grid = grid;
        // xs[i] = (ox + i) / res, so origin/size/res are recoverable exactly from the boundaries.
        this.res = (int) Math.round(1.0 / (xs[1] - xs[0]));
        this.ox = (int) Math.round(xs[0] * res);
        this.oy = (int) Math.round(ys[0] * res);
        this.oz = (int) Math.round(zs[0] * res);
        this.nx = xs.length - 1;
        this.ny = ys.length - 1;
        this.nz = zs.length - 1;
    }

    /**
     * A new grid rotated {@code quarterTurns} clockwise around Y (the block centre, voxel boundary 8).
     * Voxel {@code (gx,gy,gz)} maps to {@code (15-gz,gy,gx)} / {@code (15-gx,gy,15-gz)} /
     * {@code (gz,gy,15-gx)} for 1/2/3 quarter turns — the same transform the blockstate model
     * y-rotation applies to the OBJ. Fills the rotated grid in O(voxels), no {@code Shapes.or}.
     */
    public GridShape rotateY(int quarterTurns) {
        if (quarterTurns == 0) return this;
        int rNx = nx, rNz = nz, rOx = ox, rOz = oz;
        if (quarterTurns == 1) {          // WEST:  (x,z) -> (15-z, x)
            rNx = nz; rNz = nx; rOx = 16 - oz - nz; rOz = ox;
        } else if (quarterTurns == 2) {   // NORTH: (x,z) -> (15-x, 15-z)
            rOx = 16 - ox - nx; rOz = 16 - oz - nz;
        } else {                          // EAST:  (x,z) -> (z, 15-x)
            rNx = nz; rNz = nx; rOx = oz; rOz = 16 - ox - nx;
        }
        BitSetDiscreteVoxelShape g = new BitSetDiscreteVoxelShape(rNx, ny, rNz);
        for (int x = 0; x < nx; x++)
            for (int y = 0; y < ny; y++)
                for (int z = 0; z < nz; z++)
                    if (grid.isFull(x, y, z)) {
                        int fx = ox + x, fy = oy + y, fz = oz + z;
                        int rx, rz;
                        if (quarterTurns == 1) { rx = 15 - fz; rz = fx; }
                        else if (quarterTurns == 2) { rx = 15 - fx; rz = 15 - fz; }
                        else { rx = fz; rz = 15 - fx; }
                        g.fill(rx - rOx, fy - oy, rz - rOz);
                    }
        return new GridShape(g, GridShape.coords(rOx, rNx, res),
            GridShape.coords(oy, ny, res), GridShape.coords(rOz, rNz, res));
    }

    /**
     * Boundary coordinates for a {@code size}-voxel axis whose first voxel starts at grid index
     * {@code min}, at {@code res} voxels per block. Returns {@code size + 1} doubles spaced {@code 1/res}.
     */
    public static double[] coords(int min, int size, int res) {
        double step = 1.0 / res;
        double[] a = new double[size + 1];
        for (int i = 0; i <= size; i++) {
            a[i] = (min + i) * step;
        }
        return a;
    }
}
