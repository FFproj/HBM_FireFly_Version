package org.ffp.hbm1201machine.common.turret;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Core block of a 2x2 turret (old {@code BlockDummyable} turret footprint). The core sits at the
 * north-west corner; the three other cells are {@link TurretPartBlock}s. The visible 2x2 model is
 * drawn by the core's BER, centred one block east and south of the core.
 */
public abstract class TurretMultiCoreBlock extends AbstractTurretBlock {

    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D);

    @Override
    protected VoxelShape shape(BlockState state) {
        return SHAPE;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        for (TurretPartBlock.Cell cell : TurretPartBlock.Cell.values()) {
            if (!context.getLevel().getBlockState(pos.offset(cell.dx, 0, cell.dz))
                .canBeReplaced(context)) {
                return null;
            }
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        for (TurretPartBlock.Cell cell : TurretPartBlock.Cell.values()) {
            level.setBlock(pos.offset(cell.dx, 0, cell.dz),
                TurretPartBlock.stateFor(state.getValue(FACING), cell), Block.UPDATE_ALL);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof AbstractTurretBlockEntity turret) {
                turret.dropContents();
            }
            for (TurretPartBlock.Cell cell : TurretPartBlock.Cell.values()) {
                BlockPos partPos = pos.offset(cell.dx, 0, cell.dz);
                if (level.getBlockState(partPos).is(ModBlocks.TURRET_PART.get())) {
                    level.setBlock(partPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
