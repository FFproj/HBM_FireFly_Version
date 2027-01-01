package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.blockentity.LanternBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code BlockLantern}: a five-tall post (core + four {@code cell=true} dummy blocks above it)
 * whose lamp blinds glyphids within 7.5 blocks of the lamp at y+5.5. The whole 5.5-tall OBJ is
 * drawn by {@code LanternRenderer} from the core cell.
 */
public class LanternBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty CELL = BooleanProperty.create("cell");
    private static final VoxelShape POST = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    public LanternBlock() {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.0F)
            .sound(SoundType.METAL)
            .lightLevel(state -> 15)
            .noOcclusion()
            .requiresCorrectToolForDrops()
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false));
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH).setValue(CELL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (pos.getY() + 4 >= level.getMaxBuildHeight()) return null;
        for (int i = 1; i <= 4; i++) {
            if (!level.getBlockState(pos.above(i)).canBeReplaced(context)) return null;
        }
        return defaultBlockState()
            .setValue(FACING, context.getHorizontalDirection().getOpposite())
            .setValue(CELL, false);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return POST;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return POST;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(CELL) ? null : new LanternBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(CELL)) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof LanternBlockEntity lantern) {
                LanternBlockEntity.serverTick(lvl, pos, st, lantern);
            }
        };
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (level.isClientSide || state.getValue(CELL) || oldState.is(this)) return;
        for (int i = 1; i <= 4; i++) {
            BlockPos cellPos = pos.above(i);
            if (!level.getBlockState(cellPos).canBeReplaced()) {
                // Roll back the core and any cells already placed.
                for (int j = i - 1; j >= 0; j--) level.removeBlock(pos.above(j), false);
                return;
            }
            level.setBlock(cellPos, state.setValue(CELL, true), 3);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean isMoving) {
        if (!level.isClientSide && !isMoving && !state.is(newState.getBlock())
            && !state.getValue(CELL)) {
            for (int i = 1; i <= 4; i++) {
                BlockPos cellPos = pos.above(i);
                BlockState cell = level.getBlockState(cellPos);
                if (cell.is(this) && cell.getValue(CELL)) {
                    level.removeBlock(cellPos, false);
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    /** Breaking any cell dismantles the five-block post and drops one lantern item. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.is(this) && state.getValue(CELL)) {
            BlockPos corePos = findCore(level, pos);
            if (corePos != null) {
                level.removeBlock(corePos, false);
                for (int i = 1; i <= 4; i++) {
                    BlockPos cellPos = corePos.above(i);
                    BlockState cell = level.getBlockState(cellPos);
                    if (cell.is(this) && cell.getValue(CELL)) {
                        level.removeBlock(cellPos, false);
                    }
                }
                if (!player.isCreative()) {
                    Block.popResource(level, corePos, new ItemStack(ModBlocks.LANTERN.get()));
                }
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Nullable
    public static BlockPos findCore(Level level, BlockPos pos) {
        for (int i = 0; i <= 4; i++) {
            BlockPos p = pos.below(i);
            BlockState s = level.getBlockState(p);
            if (s.is(ModBlocks.LANTERN.get()) && !s.getValue(CELL)) return p;
        }
        return null;
    }
}
