package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code Spotlight} / {@code SpotlightModular} wall lamps. The lamp models are small wall
 * fixtures: they have no collision (players and projectiles pass through) and only a thin targeting
 * outline matching the old hand-written bounds. The blockstate faces the model's +X axis like the
 * old renderer yaw (east=0, south=90, west=180, north=270).
 */
public class SpotlightBlock extends HorizontalDirectionalBlock {

    public enum Kind {
        /** Old default type (cage lamp): half extents x .25, y .2, z .15. */
        CAGE(0.25D, 0.2D, 0.15D),
        /** Old fluorescent lamp: half extents .5, .5, .1 (modular strip). */
        FLUORO(0.5D, 0.5D, 0.1D),
        /** Old halogen flood lamp: half extents .35, .25, .2. */
        HALOGEN(0.35D, 0.25D, 0.2D);

        private final double hx;
        private final double hy;
        private final double hz;

        Kind(double hx, double hy, double hz) {
            this.hx = hx;
            this.hy = hy;
            this.hz = hz;
        }
    }

    private final Kind kind;
    private final VoxelShape[] shapes = new VoxelShape[6];

    public SpotlightBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            shapes[direction.get3DDataValue()] = shapeFor(direction, kind);
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Port of old {@code Spotlight#setBlockBoundsBasedOnState} for the four horizontal dirs. */
    private static VoxelShape shapeFor(Direction facing, Kind kind) {
        boolean alongX = facing.getAxis() == Direction.Axis.X;
        double bx;
        double by;
        double bz;
        if (alongX) {
            // Old swizzleBounds(E/W) = {bounds[2], bounds[1], bounds[0]}.
            bx = kind.hz;
            by = kind.hy;
            bz = kind.hx;
        } else {
            bx = kind.hx;
            by = kind.hy;
            bz = kind.hz;
        }
        double ox = 0.5D - facing.getStepX() * (0.5D - bx);
        double oy = 0.5D - facing.getStepY() * (0.5D - by);
        double oz = 0.5D - facing.getStepZ() * (0.5D - bz);
        return shapeBox(snap(ox - bx), snap(oy - by), snap(oz - bz),
            snap(ox + bx), snap(oy + by), snap(oz + bz));
    }

    /** Snap binary drift near 0/1 so the outline prints/collides as exact block bounds. */
    private static double snap(double v) {
        if (Math.abs(v) < 1e-6D) return 0.0D;
        if (Math.abs(v - 1.0D) < 1e-6D) return 1.0D;
        return v;
    }

    private static VoxelShape shapeBox(double x0, double y0, double z0,
                                       double x1, double y1, double z1) {
        return net.minecraft.world.level.block.Block.box(
            x0 * 16.0D, y0 * 16.0D, z0 * 16.0D, x1 * 16.0D, y1 * 16.0D, z1 * 16.0D);
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return shapes[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.empty();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal()
            ? clicked
            : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
