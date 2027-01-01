package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.ffp.hbm1201nuclear.common.blockentity.PistonInserterBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code PistonInserter}: stores one item and, on a redstone rising edge, pushes it into
 * the container in front. Simplified static model (the old piston animation is not ported).
 */
public class PistonInserterBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public PistonInserterBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PistonInserterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return level.isClientSide
            ? null
            : createTickerHelper(type, ModBlockEntities.PISTON_INSERTER.get(),
                PistonInserterBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof PistonInserterBlockEntity inserter)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            ItemStack stored = inserter.inventory().getStackInSlot(0);
            if (!stored.isEmpty()) {
                Direction facing = state.getValue(FACING);
                Block.popResourceFromFace(level, pos, facing, stored);
                inserter.inventory().setStackInSlot(0, ItemStack.EMPTY);
                inserter.setChanged();
            }
            return InteractionResult.CONSUME;
        }
        if (!held.isEmpty() && inserter.inventory().getStackInSlot(0).isEmpty()) {
            ItemStack one = held.copyWithCount(1);
            inserter.inventory().setStackInSlot(0, one);
            if (!player.getAbilities().instabuild) held.shrink(1);
            inserter.setChanged();
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide
            && level.getBlockEntity(pos) instanceof PistonInserterBlockEntity inserter) {
            ItemStack stored = inserter.inventory().getStackInSlot(0);
            if (!stored.isEmpty()) {
                Block.popResource(level, pos, stored);
                inserter.inventory().setStackInSlot(0, ItemStack.EMPTY);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
