package org.ffp.hbm1201machine.common.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Legacy multi-block DoorDecl door / silo hatch. The master cell renders all OBJ groups through
 * {@link org.ffp.hbm1201machine.client.render.LegacyDoorRenderer}; the remaining shell cells are
 * invisible {@link LegacyDoorPartBlock}s that only provide collision and click forwarding.
 */
public class LegacyDoorBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    private final LegacyDoorDecl decl;

    public LegacyDoorBlock(Properties properties, LegacyDoorDecl decl) {
        super(properties);
        this.decl = decl;
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    public LegacyDoorDecl decl() {
        return decl;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (BlockPos cell : decl.cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockPos p = pos.offset(decl.worldOffset(cell, facing));
            if (!level.isLoaded(p)) continue;
            BlockState existing = level.getBlockState(p);
            if (!existing.isAir() && !existing.canBeReplaced()) {
                if (context.getPlayer() != null && !level.isClientSide) {
                    context.getPlayer().displayClientMessage(Component.literal(
                        getName().getString() + "：放置空间受阻"), false);
                }
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing).setValue(OPEN, false);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!moved && !level.isClientSide && !oldState.is(this)) {
            placeStructure(level, pos, state);
            if (level.getBlockEntity(pos) instanceof LegacyDoorBlockEntity be) {
                be.setPowered(level.hasNeighborSignal(pos));
            }
        }
    }

    private void placeStructure(Level level, BlockPos master, BlockState masterState) {
        Direction facing = masterState.getValue(FACING);
        boolean open = masterState.getValue(OPEN);
        BlockState partState = ModBlocks.LEGACY_DOOR_PART.get().defaultBlockState()
            .setValue(LegacyDoorPartBlock.FACING, facing)
            .setValue(LegacyDoorPartBlock.OPEN, open);
        int flags = Block.UPDATE_CLIENTS;
        for (BlockPos cell : decl.cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockPos p = master.offset(decl.worldOffset(cell, facing));
            if (!level.isLoaded(p)) continue;
            BlockState current = level.getBlockState(p);
            if (!current.isAir() && !current.canBeReplaced()) continue;
            level.setBlock(p, partState, flags);
            if (level.getBlockEntity(p) instanceof LegacyDoorPartBlockEntity part) {
                part.setMaster(master, cell);
                level.sendBlockUpdated(p, partState, partState, Block.UPDATE_CLIENTS);
            }
        }
    }

    public static void removeStructure(Level level, BlockPos master, BlockState masterState) {
        if (!(masterState.getBlock() instanceof LegacyDoorBlock door)) return;
        Direction facing = masterState.getValue(FACING);
        for (BlockPos cell : door.decl().cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockPos p = master.offset(door.decl().worldOffset(cell, facing));
            if (!level.isLoaded(p)) continue;
            if (level.getBlockEntity(p) instanceof LegacyDoorPartBlockEntity part
                && master.equals(part.getMasterPos())) {
                level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            removeStructure(level, pos, state);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (level.isClientSide) return;
        if (!(level.getBlockEntity(pos) instanceof LegacyDoorBlockEntity be)) return;
        boolean signal = level.hasNeighborSignal(pos);
        if (signal != be.isPowered()) {
            be.setPowered(signal);
            setOpenState(level, pos, state, signal);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        setOpenState(level, pos, state, !state.getValue(OPEN));
        return InteractionResult.CONSUME;
    }

    public static void setOpenState(Level level, BlockPos pos, BlockState state, boolean open) {
        if (!(state.getBlock() instanceof LegacyDoorBlock door) || state.getValue(OPEN) == open) return;
        level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_CLIENTS);
        Direction facing = state.getValue(FACING);
        for (BlockPos cell : door.decl().cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockPos p = pos.offset(door.decl().worldOffset(cell, facing));
            if (!level.isLoaded(p)) continue;
            BlockState partState = level.getBlockState(p);
            if (partState.getBlock() instanceof LegacyDoorPartBlock
                && partState.getValue(LegacyDoorPartBlock.FACING) == facing
                && partState.getValue(LegacyDoorPartBlock.OPEN) != open) {
                level.setBlock(p, partState.setValue(LegacyDoorPartBlock.OPEN, open), Block.UPDATE_CLIENTS);
            }
        }
        level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
            SoundSource.BLOCKS, 1.0F, 1.0F);
        level.updateNeighborsAt(pos, state.getBlock());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        // Keep every cell clickable/selectable while open so the door can be closed again.
        return Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LegacyDoorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (type != ModBlockEntities.LEGACY_DOOR.get()) return null;
        return (tickLevel, pos, tickState, be) ->
            LegacyDoorBlockEntity.tick(tickLevel, pos, tickState, (LegacyDoorBlockEntity) be);
    }
}
