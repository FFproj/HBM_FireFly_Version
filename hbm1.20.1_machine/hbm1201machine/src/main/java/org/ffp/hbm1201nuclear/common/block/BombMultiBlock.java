package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201nuclear.common.blockentity.BombMultiBlockEntity;
import org.ffp.hbm1201nuclear.common.bomb.MultiBombBlast;

/**
 * Old {@code BombMulti}: a half-block shaped multi purpose bomb.
 *
 * <p>Four TNT charges arm it; the two free slots add extra blast power, cluster submunitions,
 * fire, radioactive waste or a chlorine gas cloud. A redstone pulse detonates it, as does any
 * remote detonator ({@link IBomb}). Sneak-right-clicking does not open the GUI, exactly like the
 * old block.</p>
 */
public class BombMultiBlock extends BaseEntityBlock implements IBomb {

    /** Old {@code setBlockBounds(0, 0, 0, 1, 8/16, 1)}. */
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);

    public BombMultiBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BombMultiBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MenuProvider provider && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, provider, buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        // Old onNeighborBlockChange only fired when the bomb was loaded.
        if (level.getBlockEntity(pos) instanceof BombMultiBlockEntity multi && multi.isLoaded()) {
            explode(level, pos);
        }
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        if (!(level.getBlockEntity(pos) instanceof BombMultiBlockEntity multi)
            || !multi.isLoaded()) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        int primary = multi.primaryType();
        int secondary = multi.secondaryType();
        // Old clearSlots() + setBlockToAir before the blast, so the drops cannot duplicate.
        multi.clear();
        level.removeBlock(pos, false);
        if (level instanceof ServerLevel server) {
            MultiBombBlast.explode(server, pos, primary, secondary);
        }
        return BombReturnCode.DETONATED;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof BombMultiBlockEntity multi) {
            // Old breakBlock dropped the six slots.
            Containers.dropContents(level, pos, multi.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
