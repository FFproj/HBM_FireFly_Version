package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.world.MultiblockOwner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code rbmk_crane_console}: bind it with the RBMK tool, then open the crane GUI. The old
 * block was a dummyable 2x2x3 volume; this port keeps the master block entity (crane state, GUI)
 * and places invisible structure cells for the rest of the volume. The master renderer draws the
 * console model and the overhead crane.
 */
public class RbmkCraneConsoleBlock extends BaseEntityBlock implements MultiblockOwner {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public RbmkCraneConsoleBlock() {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.0F, 30.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkCraneConsoleBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof RbmkCraneConsoleBlockEntity crane) {
                RbmkCraneConsoleBlockEntity.tick(crane);
            }
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (!RbmkConsoleStructure.canPlace(context.getLevel(), context.getClickedPos(),
            facing, RbmkConsoleStructure.CRANE_CELLS)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        RbmkConsoleStructure.place(level, pos, state.getValue(FACING),
            RbmkConsoleStructure.CRANE_CELLS,
            ModBlocks.RBMK_STRUCTURE_PART.get().defaultBlockState());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            RbmkConsoleStructure.deform(level, pos, state.getValue(FACING),
                RbmkConsoleStructure.CRANE_CELLS, false);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            RbmkConsoleStructure.deform(level, pos, state.getValue(FACING),
                RbmkConsoleStructure.CRANE_CELLS, false);
            if (level.getBlockEntity(pos) instanceof RbmkCraneConsoleBlockEntity crane) {
                crane.dropContents();
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void onPartBroken(Level level, BlockPos masterPos, BlockPos partPos) {
        if (level.isClientSide) return;
        BlockState state = level.getBlockState(masterPos);
        if (!(state.getBlock() instanceof RbmkCraneConsoleBlock)) return;
        if (level.getBlockEntity(masterPos) instanceof RbmkCraneConsoleBlockEntity crane) {
            crane.dropContents();
        }
        RbmkConsoleStructure.deformAndDrop(level, masterPos, partPos, state.getValue(FACING),
            RbmkConsoleStructure.CRANE_CELLS, ModItems.RBMK_CRANE_CONSOLE.get());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof RbmkCraneConsoleBlockEntity crane) {
            NetworkHooks.openScreen(serverPlayer, crane, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.LevelAccessor level,
                             BlockPos pos, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
}
