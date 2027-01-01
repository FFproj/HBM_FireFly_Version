package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code BlockFallout}: a 1/8-block ash layer left by {@code EntityFalloutRain}. Walking on it
 * applies radiation (old 10-minute level-0 potion; shortened here so the ported effect is usable).
 * Breaking it drops {@code item_fallout} through the block loot table (old
 * {@code getItemDropped}), and left-clicking it contaminates the player through
 * {@code FalloutBlockEvents} (old {@code onBlockClicked}).
 */
public class FalloutBlock extends Block {

    /** Old used a fixed 1/8-block layer. */
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D);

    public FalloutBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.isFaceSturdy(level, pos.below(), Direction.UP)
            || below.is(BlockTags.LEAVES)
            || below.is(this);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
                                  LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            // Old onEntityWalking: 10 minutes of level-0 radiation; shortened to 10 s here.
            ModEffects.giveRadiation(living, 10 * 20, 0);
        }
        super.stepOn(level, pos, state, entity);
    }

    /** Properties shared by the registry entry (the ash layer is soft and non-occluding). */
    public static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .strength(0.2F)
            .sound(SoundType.SAND)
            .noOcclusion()
            .isViewBlocking((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false);
    }
}
