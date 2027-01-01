package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.energy.CableTier;
import org.ffp.hbm1201machine.common.blockentity.CableBoxBlockEntity;

/**
 * Old {@code PowerCableBox}: five box-cable sizes. 1.7 used metadata 0..4; the port uses
 * {@code red_cable_box_<size>}. Unlike the fluid box duct there is no wider junction: the
 * junction bounds move with the duct ({@code jLower = lower}).
 */
public final class CableBoxBlock extends CableBlock {

    private final int size;

    public CableBoxBlock(int size) {
        super(CableTier.LV);
        this.size = size;
    }

    public int size() {
        return size;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableBoxBlockEntity(pos, state);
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

    public static VoxelShape shapeFor(int size, BlockState state) {
        int mask = (state.getValue(EAST) ? 32 : 0) | (state.getValue(WEST) ? 16 : 0)
            | (state.getValue(UP) ? 8 : 0) | (state.getValue(DOWN) ? 4 : 0)
            | (state.getValue(SOUTH) ? 2 : 0) | (state.getValue(NORTH) ? 1 : 0);
        float lower = 0.125F + size * 0.0625F;
        float upper = 1F - lower;

        if (mask == 0) return box(lower, lower, lower, upper, upper, upper);
        if (mask == 0b100000 || mask == 0b010000 || mask == 0b110000) {
            return box(0F, lower, lower, 1F, upper, upper);
        }
        if (mask == 0b001000 || mask == 0b000100 || mask == 0b001100) {
            return box(lower, 0F, lower, upper, 1F, upper);
        }
        if (mask == 0b000010 || mask == 0b000001 || mask == 0b000011) {
            return box(lower, lower, 0F, upper, upper, 1F);
        }

        VoxelShape shape = box(lower, lower, lower, upper, upper, upper);
        if (state.getValue(EAST)) shape = Shapes.or(shape, box(upper, lower, lower, 1F, upper, upper));
        if (state.getValue(WEST)) shape = Shapes.or(shape, box(0F, lower, lower, lower, upper, upper));
        if (state.getValue(UP)) shape = Shapes.or(shape, box(lower, upper, lower, upper, 1F, upper));
        if (state.getValue(DOWN)) shape = Shapes.or(shape, box(lower, 0F, lower, upper, lower, upper));
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, box(lower, lower, upper, upper, upper, 1F));
        if (state.getValue(NORTH)) shape = Shapes.or(shape, box(lower, lower, 0F, upper, upper, lower));
        return shape;
    }

    private static VoxelShape box(float x0, float y0, float z0, float x1, float y1, float z1) {
        return Shapes.box(x0, y0, z0, x1, y1, z1);
    }
}
