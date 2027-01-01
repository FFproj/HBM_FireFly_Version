package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.block.IBomb;
import org.ffp.hbm1201nuclear.common.block.IBomb.BombReturnCode;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code LaunchPadRusted}: a 3x3 rusty silo pad whose corners are full columns and whose
 * edge cells form a half-height deck. The model is the small silo OBJ with a weathered texture.
 */
public class LaunchPadRustedBlock extends BaseEntityBlock implements IBomb {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape PLATE = Block.box(0.0D, 8.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    public LaunchPadRustedBlock() {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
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
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                if (!level.getBlockState(pos.offset(dx, 0, dz)).canBeReplaced(context)) {
                    return null;
                }
            }
        }
        return defaultBlockState().setValue(FACING,
            context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return PLATE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return PLATE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LaunchPadRustedBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof LaunchPadRustedBlockEntity pad) {
                LaunchPadRustedBlockEntity.serverTick(lvl, pos, st, pad);
            }
        };
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (level.isClientSide || oldState.is(state.getBlock())) return;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                boolean corner = dx != 0 && dz != 0;
                Block part = corner ? ModBlocks.LAUNCH_PAD_RUSTED_CORNER.get()
                    : ModBlocks.LAUNCH_PAD_RUSTED_PLATE.get();
                level.setBlock(pos.offset(dx, 0, dz), part.defaultBlockState(), 3);
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && !isMoving) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos partPos = pos.offset(dx, 0, dz);
                    BlockState partState = level.getBlockState(partPos);
                    if (!partState.is(ModBlocks.LAUNCH_PAD_RUSTED_CORNER.get())
                        && !partState.is(ModBlocks.LAUNCH_PAD_RUSTED_PLATE.get())) {
                        continue;
                    }
                    if (LaunchPadRustedPartBlock.findMaster(level, partPos)
                        != level.getBlockEntity(pos)) {
                        continue;
                    }
                    level.removeBlock(partPos, false);
                }
            }
            if (level.getBlockEntity(pos) instanceof LaunchPadRustedBlockEntity pad) {
                for (int slot = 0; slot < pad.inventory().getSlots(); slot++) {
                    ItemStack stack = pad.inventory().getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        Block.popResource(level, pos, stack.copy());
                        pad.inventory().setStackInSlot(slot, ItemStack.EMPTY);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof LaunchPadRustedBlockEntity pad
                && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, pad, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof LaunchPadRustedBlockEntity pad)) {
            return BombReturnCode.ERROR_NO_BOMB;
        }
        return pad.launchFromDesignatorCode();
    }
}
