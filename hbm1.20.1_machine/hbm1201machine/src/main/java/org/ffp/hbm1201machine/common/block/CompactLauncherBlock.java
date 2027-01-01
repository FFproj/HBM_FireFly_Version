package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201nuclear.common.block.IBomb;
import org.ffp.hbm1201machine.common.blockentity.CompactLauncherBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code CompactLauncher}: a 3x3 launcher made of a core plus eight dummies.
 *
 * <p>The four corners are full-height port blocks, the four edge midpoints are 1/16 plates; the
 * core itself is a flat plane at y+1. Old placement destroyed the ring after placing; this port
 * validates the ring first and refuses the placement instead.</p>
 */
public class CompactLauncherBlock extends BaseEntityBlock implements IBomb {

    private static final VoxelShape TOP_PLANE = Block.box(0.0D, 15.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    public CompactLauncherBlock() {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.METAL)
            .noOcclusion());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return TOP_PLANE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return TOP_PLANE;
    }

    @Nullable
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
        return defaultBlockState();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompactLauncherBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof CompactLauncherBlockEntity launcher) {
                CompactLauncherBlockEntity.serverTick(lvl, pos, st, launcher);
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
                Block part = corner ? ModBlocks.COMPACT_LAUNCHER_PORT.get()
                    : ModBlocks.COMPACT_LAUNCHER_PLATE.get();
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
                    BlockPos part = pos.offset(dx, 0, dz);
                    BlockState partState = level.getBlockState(part);
                    if (partState.is(ModBlocks.COMPACT_LAUNCHER_PORT.get())
                        || partState.is(ModBlocks.COMPACT_LAUNCHER_PLATE.get())) {
                        level.removeBlock(part, false);
                    }
                }
            }
            if (level.getBlockEntity(pos) instanceof CompactLauncherBlockEntity launcher) {
                for (int slot = 0; slot < launcher.inventory().getSlots(); slot++) {
                    ItemStack stack = launcher.inventory().getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        Block.popResource(level, pos, stack.copy());
                        launcher.inventory().setStackInSlot(slot, ItemStack.EMPTY);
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
            if (be instanceof CompactLauncherBlockEntity launcher
                && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, launcher, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Old {@code IBomb}: only the core answers; the dummies never do. */
    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        if (!(level.getBlockEntity(pos) instanceof CompactLauncherBlockEntity launcher)) {
            return BombReturnCode.ERROR_NO_BOMB;
        }
        if (!launcher.canLaunch() || !launcher.hasDesignator()) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        launcher.launchFromDesignator();
        return BombReturnCode.LAUNCHED;
    }
}
