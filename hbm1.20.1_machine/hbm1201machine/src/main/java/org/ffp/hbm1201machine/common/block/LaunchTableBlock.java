package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code LaunchTable}: a solid 9x9 deck drawn by {@link
 * org.ffp.hbm1201machine.client.render.LaunchTableRenderer}. This slice only carries the mast
 * (missile slot, target coordinates, fire button); power, solid/fluid fuel and the designator
 * are M2b-2/M2b-3.
 */
public class LaunchTableBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public LaunchTableBlock() {
        this(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.METAL));
    }

    public LaunchTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // Base, pad and tower come from LaunchTableRenderer (old getRenderType() == -1).
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,
            context.getHorizontalDirection().getOpposite());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LaunchTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof LaunchTableBlockEntity table) {
                LaunchTableBlockEntity.serverTick(lvl, pos, st, table);
            }
        };
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (level.isClientSide || oldState.is(state.getBlock())) return;
        // Old LaunchTable: the eight cross cells get plate/port dummies first, then the whole
        // 9x9 square is filled, so the deck collision matches launch_table_base.obj.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx == 0 && dz == 0) continue;
                placePart(level, pos.offset(dx, 0, dz));
            }
        }
    }

    private static void placePart(Level level, BlockPos part) {
        if (level.getBlockState(part).isAir()) {
            level.setBlock(part, ModBlocks.LAUNCH_TABLE_PART.get().defaultBlockState(), 3);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    removePart(level, pos.offset(dx, 0, dz));
                }
            }
            // The loot table only drops the table item; keep the loaded missile/designator and
            // the fuel containers like the other launcher cores do.
            if (!level.isClientSide && !isMoving
                && level.getBlockEntity(pos) instanceof
                org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity table) {
                for (int slot = 0; slot < table.inventory().getSlots(); slot++) {
                    ItemStack stack = table.inventory().getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        Block.popResource(level, pos, stack.copy());
                        table.inventory().setStackInSlot(slot, ItemStack.EMPTY);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    private static void removePart(Level level, BlockPos part) {
        if (level.getBlockState(part).is(ModBlocks.LAUNCH_TABLE_PART.get())) {
            level.removeBlock(part, false);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof LaunchTableBlockEntity table
                && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, table, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
