package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.blockentity.PipeAnchorBlockEntity;

/**
 * Old {@code FluidPipeAnchor}: a stub mounted on one face, conducting only through that face.
 *
 * <p>The old 10 m remote-anchor links are not implemented yet; this is a local six-side topology
 * node with five sides blocked, so it behaves as a pipe endpoint on the mounted side.
 */
public class PipeAnchorBlock extends FluidPipeBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public PipeAnchorBlock() {
        super();
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(FACING, context.getClickedFace());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PipeAnchorBlockEntity(pos, state);
    }

    /** The open side is opposite the clicked/mounted face. */
    public static Direction openSide(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return shapeFor(state);
    }

    /** 8×8×8 core plus a stub to the open face. */
    public static VoxelShape shapeFor(BlockState state) {
        Direction open = openSide(state);
        float min = 4F / 16F;
        float max = 12F / 16F;
        VoxelShape core = Shapes.box(min, min, min, max, max, max);
        return switch (open) {
            case DOWN -> Shapes.or(core, Shapes.box(min, 0F, min, max, min, max));
            case UP -> Shapes.or(core, Shapes.box(min, max, min, max, 1F, max));
            case NORTH -> Shapes.or(core, Shapes.box(min, min, 0F, max, max, min));
            case SOUTH -> Shapes.or(core, Shapes.box(min, min, max, max, max, 1F));
            case WEST -> Shapes.or(core, Shapes.box(0F, min, min, min, max, max));
            case EAST -> Shapes.or(core, Shapes.box(max, min, min, 1F, max, max));
        };
    }
}
