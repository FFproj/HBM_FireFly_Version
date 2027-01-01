package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.MachineDef;

/**
 * Six-direction machine variant. The old HBM {@code MachineFan} uses
 * {@code BlockPistonBase.determineOrientation} (the fan blows in the direction the player looks), so
 * it needs a 6-way {@code FACING} instead of the usual horizontal one. Its six model variants are
 * pre-rotated OBJs (see {@code gen/gen_fan_6way.mjs}); the blockstate carries no x/y rotation.
 *
 * <p>Collision is a full cube (the old fan is a full block for collision; only its render model is
 * hollow). {@link MachineBlock}'s facing-indexed shape array cannot be used with the 6-way property
 * ({@code get2DDataValue()} is -1 for UP/DOWN), hence the overrides.
 */
public class SixWayMachineBlock extends MachineBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public SixWayMachineBlock(MachineDef def) {
        super(def);
        // MachineBlock's constructor skips its own default when the property is absent (see the guard
        // there); the 6-way default is set here.
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }
}
