package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumnKind;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * RBMK autoloader: sits above a fuel channel and swaps rods from its 9+9 inventory. Like the old
 * {@code RBMKAutoloader} dummyable it occupies a nine-cell vertical rack; the model itself is
 * drawn by the block-entity renderer from the master cell.
 */
public class RbmkAutoloaderBlock extends RbmkColumnBlock implements MultiblockOwner {

    public RbmkAutoloaderBlock() {
        // Functional column (not a UI instrument): it must keep ticking and stay in the reactor
        // graph even though it never intercepts flux.
        super(RbmkColumnKind.STORAGE);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** Old bounding boxes: a 0.25-wide pole for four blocks, then a full one-block head. */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return Shapes.or(
            box(7.0D, 0.0D, 7.0D, 9.0D, 64.0D, 9.0D),
            box(0.0D, 64.0D, 0.0D, 16.0D, 144.0D, 16.0D));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkAutoloaderBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!RbmkConsoleStructure.canPlace(context.getLevel(), context.getClickedPos(),
            Direction.EAST, RbmkConsoleStructure.AUTOLOADER_CELLS)) {
            return null;
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        RbmkConsoleStructure.place(level, pos, Direction.EAST,
            RbmkConsoleStructure.AUTOLOADER_CELLS,
            ModBlocks.RBMK_STRUCTURE_PART.get().defaultBlockState());
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            RbmkConsoleStructure.deform(level, pos, Direction.EAST,
                RbmkConsoleStructure.AUTOLOADER_CELLS, false);
            if (level.getBlockEntity(pos) instanceof RbmkAutoloaderBlockEntity loader) {
                loader.dropContents();
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onPartBroken(Level level, BlockPos masterPos, BlockPos partPos) {
        if (level.isClientSide) return;
        if (level.getBlockEntity(masterPos) instanceof RbmkAutoloaderBlockEntity loader) {
            loader.dropContents();
        }
        RbmkConsoleStructure.deformAndDrop(level, masterPos, partPos, Direction.EAST,
            RbmkConsoleStructure.AUTOLOADER_CELLS, ModItems.RBMK_AUTOLOADER.get());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof RbmkAutoloaderBlockEntity loader) {
            NetworkHooks.openScreen(serverPlayer, loader, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
