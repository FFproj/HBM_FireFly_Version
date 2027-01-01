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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Dummy cell of a 2x2 turret. Holds no block entity: uses and breaks are forwarded to the core
 * one or two blocks to the west/north.
 */
public class TurretPartBlock extends Block {

    /** Cell position relative to the core. */
    public enum Cell implements net.minecraft.util.StringRepresentable {
        EAST(1, 0),
        SOUTH(0, 1),
        SOUTHEAST(1, 1);

        public final int dx;
        public final int dz;

        Cell(int dx, int dz) {
            this.dx = dx;
            this.dz = dz;
        }

        public BlockPos core(BlockPos part) {
            return part.offset(-this.dx, 0, -this.dz);
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Cell> PART = EnumProperty.create("part", Cell.class);
    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D);

    public static BlockState stateFor(Direction facing, Cell cell) {
        return ModBlocks.TURRET_PART.get().defaultBlockState()
            .setValue(FACING, facing)
            .setValue(PART, cell);
    }

    public TurretPartBlock() {
        super(Properties.of()
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(net.minecraft.world.level.block.SoundType.METAL)
            .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(PART, Cell.EAST));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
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

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockPos corePos = state.getValue(PART).core(pos);
        if (level.getBlockEntity(corePos) instanceof AbstractTurretBlockEntity turret) {
            return AbstractTurretBlock.handleUse(turret, level, player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            BlockPos corePos = state.getValue(PART).core(pos);
            BlockState coreState = level.getBlockState(corePos);
            if (coreState.getBlock() instanceof TurretMultiCoreBlock) {
                level.removeBlock(corePos, false);
                Block.popResource(level, corePos, new ItemStack(coreState.getBlock()));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
