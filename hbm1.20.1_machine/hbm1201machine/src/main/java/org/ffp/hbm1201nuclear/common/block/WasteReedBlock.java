package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

import java.util.List;

/** Old plant_reeds: bottom / middle / top, three blocks tall, item drops only from the bottom. */
public class WasteReedBlock extends BushBlock {

    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    private static final VoxelShape SHAPE = box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    public WasteReedBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 2) return null;
        if (!level.getBlockState(pos.above()).canBeReplaced(context)
            || !level.getBlockState(pos.above(2)).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(PART, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer,
                            ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(PART, 1), 3);
        level.setBlock(pos.above(2), state.setValue(PART, 2), 3);
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level,
                              BlockPos pos) {
        int part = state.getValue(PART);
        if (part == 0) return super.canSurvive(state, level, pos);
        BlockState below = level.getBlockState(pos.below());
        return below.is(this) && below.getValue(PART) == part - 1;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state,
                                  net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide) {
            int part = state.getValue(PART);
            for (int i = 0; i < 3; i++) {
                if (i == part) continue;
                BlockPos other = pos.offset(0, i - part, 0);
                BlockState otherState = level.getBlockState(other);
                if (otherState.is(this) && otherState.getValue(PART) == i) {
                    level.destroyBlock(other, false);
                }
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state,
                                    net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        if (state.getValue(PART) != 0) return List.of();
        return super.getDrops(state, params);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK)
            || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
            || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)
            || state.is(ModBlocks.DIRT_DEAD.get()) || state.is(ModBlocks.DIRT_OILY.get())
            || state.is(ModBlocks.WASTE_EARTH.get()) || state.is(ModBlocks.WASTE_MYCELIUM.get())
            || super.mayPlaceOn(state, level, pos);
    }
}
