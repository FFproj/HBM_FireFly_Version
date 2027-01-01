package org.ffp.hbm1201machine.common.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/** Invisible shell cell of a {@link LegacyDoorBlock}; collision + click forwarding only. */
public class LegacyDoorPartBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public LegacyDoorPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LegacyDoorPartBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        BlockPos master = findMaster(level, pos);
        if (master == null) return InteractionResult.PASS;
        BlockState masterState = level.getBlockState(master);
        if (!(masterState.getBlock() instanceof LegacyDoorBlock)) return InteractionResult.PASS;
        LegacyDoorBlock.setOpenState(level, master, masterState, !masterState.getValue(LegacyDoorBlock.OPEN));
        return InteractionResult.CONSUME;
    }

    @Nullable
    private static BlockPos findMaster(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof LegacyDoorPartBlockEntity part
            && part.getMasterPos() != null) {
            BlockPos master = part.getMasterPos();
            BlockState ms = level.getBlockState(master);
            if (ms.getBlock() instanceof LegacyDoorBlock door) {
                Direction facing = ms.getValue(LegacyDoorBlock.FACING);
                for (BlockPos cell : door.decl().cells()) {
                    if (cell.equals(BlockPos.ZERO)) continue;
                    if (master.offset(door.decl().worldOffset(cell, facing)).equals(pos)) {
                        return master;
                    }
                }
            }
        }
        // Fallback for a shell cell whose block entity data was not synced yet: find its door nearby.
        BlockPos.MutableBlockPos scan = new BlockPos.MutableBlockPos();
        for (int dx = -16; dx <= 16; dx++) {
            for (int dy = -4; dy <= 24; dy++) {
                for (int dz = -16; dz <= 16; dz++) {
                    BlockPos p = scan.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    BlockState s = level.getBlockState(p);
                    if (!(s.getBlock() instanceof LegacyDoorBlock door)) continue;
                    Direction facing = s.getValue(LegacyDoorBlock.FACING);
                    for (BlockPos cell : door.decl().cells()) {
                        if (cell.equals(BlockPos.ZERO)) continue;
                        if (p.offset(door.decl().worldOffset(cell, facing)).equals(pos)) {
                            return p.immutable();
                        }
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LegacyDoorPartBlockEntity part
            && part.getMasterPos() != null) {
            BlockPos master = part.getMasterPos();
            BlockState masterState = level.getBlockState(master);
            if (masterState.getBlock() instanceof LegacyDoorBlock) {
                LegacyDoorBlock.removeStructure(level, master, masterState);
                level.removeBlock(master, false);
                Block.popResource(level, pos, new ItemStack(masterState.getBlock()));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof LegacyDoorPartBlockEntity part
            && part.getMasterPos() != null) {
            BlockState master = level.getBlockState(part.getMasterPos());
            if (master.getBlock() instanceof LegacyDoorBlock) {
                return new ItemStack(master.getBlock().asItem());
            }
        }
        return ItemStack.EMPTY;
    }
}
