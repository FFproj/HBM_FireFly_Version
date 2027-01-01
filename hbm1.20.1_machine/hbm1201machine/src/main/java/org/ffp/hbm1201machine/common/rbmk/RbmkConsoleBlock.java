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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * Old 15x15 reactor console. The old block was a dummyable 2x4x5 volume with one OBJ model; the
 * port keeps the single master block entity (grid scan, screens, GUI) and places invisible
 * structure cells for the rest of the old volume. The whole model is drawn by the master's
 * block entity renderer.
 */
public class RbmkConsoleBlock extends RbmkInstrumentBlock implements MultiblockOwner {

    public RbmkConsoleBlock() {
        super(RbmkColumnKind.INSTRUMENT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** The console is a full dummyable cell, not a 3/4 mini panel. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(
        BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
        net.minecraft.world.phys.shapes.CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.block();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkConsoleBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (!RbmkConsoleStructure.canPlace(context.getLevel(), context.getClickedPos(),
            facing, RbmkConsoleStructure.CONSOLE_CELLS)) {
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
            RbmkConsoleStructure.CONSOLE_CELLS,
            ModBlocks.RBMK_STRUCTURE_PART.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof RbmkColumnBlockEntity console) {
            console.setLid(false);
        }
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            RbmkConsoleStructure.deform(level, pos, state.getValue(FACING),
                RbmkConsoleStructure.CONSOLE_CELLS, false);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onPartBroken(Level level, BlockPos masterPos, BlockPos partPos) {
        if (level.isClientSide) return;
        BlockState state = level.getBlockState(masterPos);
        if (!(state.getBlock() instanceof RbmkConsoleBlock)) return;
        RbmkConsoleStructure.deformAndDrop(level, masterPos, partPos, state.getValue(FACING),
            RbmkConsoleStructure.CONSOLE_CELLS, ModItems.RBMK_CONSOLE.get());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof RbmkConsoleBlockEntity console) {
            NetworkHooks.openScreen(serverPlayer, console,
                buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
