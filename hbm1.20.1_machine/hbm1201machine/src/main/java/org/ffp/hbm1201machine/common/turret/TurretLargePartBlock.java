package org.ffp.hbm1201machine.common.turret;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Dummy cell of a 4x4 artillery turret. {@code DX}/{@code DZ} are the distance back to the core
 * (0..3, core at the north-west corner). The cells on the core's own row/column need 0, so the
 * range must include it; a 1..3 range crashed on placement (CMD-893 follow-up).
 */
public class TurretLargePartBlock extends Block {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 3);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 3);
    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D);

    public static BlockState stateFor(Direction facing, int dx, int dz) {
        return ModBlocks.TURRET_PART_LARGE.get().defaultBlockState()
            .setValue(FACING, facing)
            .setValue(DX, dx)
            .setValue(DZ, dz);
    }

    public TurretLargePartBlock() {
        super(Properties.of()
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(net.minecraft.world.level.block.SoundType.METAL)
            .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(DX, 1)
            .setValue(DZ, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DX, DZ);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    private static BlockPos core(BlockState state, BlockPos part) {
        return part.offset(-state.getValue(DX), 0, -state.getValue(DZ));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockPos corePos = core(state, pos);
        if (level.getBlockEntity(corePos) instanceof AbstractTurretBlockEntity turret) {
            return AbstractTurretBlock.handleUse(turret, level, player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            BlockPos corePos = core(state, pos);
            BlockState coreState = level.getBlockState(corePos);
            if (coreState.getBlock() instanceof TurretLargeCoreBlock) {
                level.removeBlock(corePos, false);
                Block.popResource(level, corePos, new ItemStack(coreState.getBlock()));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
