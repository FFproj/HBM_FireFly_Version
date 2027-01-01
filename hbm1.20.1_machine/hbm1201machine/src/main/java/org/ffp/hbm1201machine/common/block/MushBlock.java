package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModBlocks;

import java.util.Set;

/** Old {@code BlockMush}: a small glowing mushroom that can grow into a huge one. */
public class MushBlock extends BushBlock implements BonemealableBlock {

    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 8, 12);
    private static final Set<String> WASTE_SOIL = Set.of(
        "waste_earth", "waste_mycelium", "waste_trinitite", "waste_trinitite_red",
        "block_waste", "block_waste_painted", "block_waste_vitrified");

    public MushBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id != null && id.getNamespace().equals("hbm1201nuclear")
            && WASTE_SOIL.contains(id.getPath())) {
            return true;
        }
        return super.mayPlaceOn(state, level, pos);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ResourceLocation below = ForgeRegistries.BLOCKS.getKey(
            level.getBlockState(pos.below()).getBlock());
        if (below != null && below.getNamespace().equals("hbm1201nuclear")
            && below.getPath().equals("waste_earth") && random.nextInt(5) == 0) {
            Block mycelium = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation("hbm1201nuclear", "waste_mycelium"));
            if (mycelium != null) level.setBlockAndUpdate(pos.below(),
                mycelium.defaultBlockState());
        }
        if (random.nextInt(25) != 0) return;
        int count = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -4, -4), pos.offset(4, 4, 4))) {
            if (level.getBlockState(p).is(this)) count++;
            if (count >= 3) return;
        }
        BlockPos target = pos.offset(random.nextInt(5) - 2,
            random.nextInt(3) - 2, random.nextInt(5) - 2);
        if (level.isEmptyBlock(target) && mayPlaceOn(level.getBlockState(target.below()),
            level, target.below())) {
            level.setBlockAndUpdate(target, defaultBlockState());
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state,
                                         boolean isClient) {
        return level.isEmptyBlock(pos.above()) && pos.getY() + 11 < level.getMaxBuildHeight();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos,
                                     BlockState state) {
        return random.nextFloat() < 0.4F;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos,
                                BlockState state) {
        growHuge(level, pos);
    }

    /** Old {@code HugeMush.generate}: a stack of 3x3, 5x5 and 9x9 layers plus a stem. */
    public static void growHuge(ServerLevel level, BlockPos pos) {
        if (pos.getY() + 11 >= level.getMaxBuildHeight()) return;
        BlockState cap = ModBlocks.MUSH_BLOCK.get().defaultBlockState();
        BlockState stem = ModBlocks.MUSH_BLOCK_STEM.get().defaultBlockState();
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            level.setBlock(pos.offset(i, 0, j), cap, 3);
            level.setBlock(pos.offset(i, 3, j), cap, 3);
        }
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
            level.setBlock(pos.offset(i, 5, j), cap, 3);
        }
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) {
            for (int k = 0; k < 3; k++) level.setBlock(pos.offset(i, 6 + k, j), cap, 3);
        }
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) {
            level.setBlock(pos.offset(i, 9, j), cap, 3);
        }
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            level.setBlock(pos.offset(i, 10, j), cap, 3);
        }
        for (int i = 0; i < 8; i++) level.setBlock(pos.above(i), stem, 3);
    }
}
