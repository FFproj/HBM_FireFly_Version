package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Old BlockGrate: a 1/8-thick steel grate selectable at ten heights (0..7 inside the block, 8/9 hanging
 * just above/below it). Shift-placing on a ceiling/floor with clearance selects the hanging variant.
 */
public class GrateBlock extends Block {

    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, 9);
    private static final VoxelShape[] SHAPES = new VoxelShape[10];

    static {
        for (int h = 0; h <= 9; h++) {
            int fromY = h == 9 ? -2 : h * 2;
            SHAPES[h] = Block.box(0, fromY, 0, 16, fromY + 2, 16);
        }
    }

    public GrateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HEIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEIGHT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        if (clicked == Direction.DOWN) return defaultBlockState().setValue(HEIGHT, 7);
        if (clicked == Direction.UP) return defaultBlockState().setValue(HEIGHT, 0);
        double localY = context.getClickLocation().y - context.getClickedPos().getY();
        return defaultBlockState().setValue(HEIGHT, Mth.clamp(Mth.floor(localY * 8.0D), 0, 7));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                             ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer == null || !placer.isShiftKeyDown()) return;
        int height = state.getValue(HEIGHT);
        if (height == 0 && hasClearanceBelow(level, pos)) {
            level.setBlock(pos, state.setValue(HEIGHT, 9), 3);
        } else if (height == 7 && hasClearanceAbove(level, pos)) {
            level.setBlock(pos, state.setValue(HEIGHT, 8), 3);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (level.isClientSide) return;
        int height = state.getValue(HEIGHT);
        if ((height == 8 && !hasClearanceAbove(level, pos))
            || (height == 9 && !hasClearanceBelow(level, pos))) {
            level.destroyBlock(pos, true);
        }
    }

    private static boolean hasClearanceBelow(LevelReader level, BlockPos pos) {
        BlockPos supportPos = pos.below();
        BlockState support = level.getBlockState(supportPos);
        if (support.isAir()) return false;
        VoxelShape collision = support.getCollisionShape(level, supportPos, CollisionContext.empty());
        return collision.isEmpty() || collision.max(Direction.Axis.Y) < 0.95D;
    }

    private static boolean hasClearanceAbove(LevelReader level, BlockPos pos) {
        BlockPos supportPos = pos.above();
        BlockState support = level.getBlockState(supportPos);
        if (support.isAir()) return false;
        VoxelShape collision = support.getCollisionShape(level, supportPos, CollisionContext.empty());
        return collision.isEmpty() || collision.min(Direction.Axis.Y) > 0.05D;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPES[state.getValue(HEIGHT)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return SHAPES[state.getValue(HEIGHT)];
    }
}
