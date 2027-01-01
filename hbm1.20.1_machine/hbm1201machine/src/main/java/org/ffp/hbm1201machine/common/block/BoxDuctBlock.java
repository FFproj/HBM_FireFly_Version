package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.ffp.hbm1201machine.common.blockentity.BoxDuctBlockEntity;

/**
 * Old {@code FluidDuctBox}: 3 materials × 5 sizes, 15 registered blocks.
 *
 * <p>Networking/filter/topology are inherited from {@link FluidPipeBlock}; only the box shape
 * changes. 1.7 packed material and size into metadata; this port uses fifteen block ids
 * ({@code fluid_duct_box_<material>_<size>}) with the same lower/junction bounds.
 */
public class BoxDuctBlock extends FluidPipeBlock {

    /** 0 = silver, 1 = copper, 2 = white. */
    private final int material;
    /** 0..4; each step shrinks the duct by one pixel per side. */
    private final int size;

    public BoxDuctBlock(int material, int size) {
        super();
        this.material = material;
        this.size = size;
    }

    public int material() {
        return material;
    }

    public int size() {
        return size;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoxDuctBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return shapeFor(size, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return shapeFor(size, state);
    }

    /** 1.7 {@code setBlockBoundsBasedOnState}, expressed as a union of boxes. */
    public static VoxelShape shapeFor(int size, BlockState state) {
        boolean pX = state.getValue(EAST), nX = state.getValue(WEST);
        boolean pY = state.getValue(UP), nY = state.getValue(DOWN);
        boolean pZ = state.getValue(SOUTH), nZ = state.getValue(NORTH);
        int mask = (pX ? 32 : 0) | (nX ? 16 : 0) | (pY ? 8 : 0) | (nY ? 4 : 0)
            | (pZ ? 2 : 0) | (nZ ? 1 : 0);
        int count = Integer.bitCount(mask);

        float lower = 0.125F + size * 0.0625F;
        float upper = 1F - lower;
        float jLower = 0.0625F + size * 0.0625F;
        float jUpper = 1F - jLower;

        if (mask == 0) return box(jLower, jLower, jLower, jUpper, jUpper, jUpper);
        if (mask == 0b100000 || mask == 0b010000 || mask == 0b110000) {
            return box(0F, lower, lower, 1F, upper, upper);
        }
        if (mask == 0b001000 || mask == 0b000100 || mask == 0b001100) {
            return box(lower, 0F, lower, upper, 1F, upper);
        }
        if (mask == 0b000010 || mask == 0b000001 || mask == 0b000011) {
            return box(lower, lower, 0F, upper, upper, 1F);
        }

        float c = count != 2 ? jLower : lower;
        float cU = 1F - c;
        VoxelShape shape = box(c, c, c, cU, cU, cU);
        if (pX) shape = Shapes.or(shape, box(cU, lower, lower, 1F, upper, upper));
        if (nX) shape = Shapes.or(shape, box(0F, lower, lower, c, upper, upper));
        if (pY) shape = Shapes.or(shape, box(lower, cU, lower, upper, 1F, upper));
        if (nY) shape = Shapes.or(shape, box(lower, 0F, lower, upper, c, upper));
        if (pZ) shape = Shapes.or(shape, box(lower, lower, cU, upper, upper, 1F));
        if (nZ) shape = Shapes.or(shape, box(lower, lower, 0F, upper, upper, c));
        return shape;
    }

    private static VoxelShape box(float x0, float y0, float z0, float x1, float y1, float z1) {
        return Shapes.box(x0, y0, z0, x1, y1, z1);
    }

    /** Convenience for the blockstate/model generators and probes. */
    public static Direction[] directions() {
        return Direction.values();
    }
}
