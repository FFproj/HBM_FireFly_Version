package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.conveyor.IConveyorBelt;
import org.ffp.hbm1201machine.common.entity.EntityMovingItem;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.jetbrains.annotations.Nullable;

/** Old {@code BlockConveyor} (classic straight belt): carries dropped items along FACING. */
public class ConveyorBlock extends Block implements IConveyorBelt {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.25D, 1.0D);

    public ConveyorBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof ItemEntity item) {
            convert(item, pos);
        }
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        if (entity instanceof ItemEntity item) {
            convert(item, item.blockPosition());
        }
    }

    private void convert(ItemEntity item, BlockPos pos) {
        Level level = item.level();
        if (level.isClientSide || item.tickCount <= 10 || item.isRemoved()) {
            return;
        }
        EntityMovingItem moving = new EntityMovingItem(ModEntities.MOVING_ITEM.get(), level);
        moving.setItemStack(item.getItem().copy());
        Vec3 snap = getClosestSnappingPosition(level, pos, item.position());
        moving.moveTo(snap.x, snap.y, snap.z, 0.0F, 0.0F);
        level.addFreshEntity(moving);
        item.discard();
    }

    @Override
    public boolean canItemStay(Level level, BlockPos pos, Vec3 itemPos) {
        return level.getBlockState(pos).is(this);
    }

    @Override
    public Vec3 getTravelLocation(Level level, BlockPos pos, Vec3 itemPos, double speed) {
        Direction dir = travelDirection(level, pos);
        Vec3 snap = getClosestSnappingPosition(level, pos, itemPos);
        Vec3 dest = snap.add(dir.getStepX() * speed, dir.getStepY() * speed,
            dir.getStepZ() * speed);
        Vec3 motion = dest.subtract(itemPos);
        double len = motion.length();
        if (len < 1.0E-6D) {
            return itemPos;
        }
        return itemPos.add(motion.scale(speed / len));
    }

    @Override
    public Vec3 getClosestSnappingPosition(Level level, BlockPos pos, Vec3 itemPos) {
        Direction dir = travelDirection(level, pos);
        double x = Math.max(pos.getX(), Math.min(pos.getX() + 1.0D, itemPos.x));
        double z = Math.max(pos.getZ(), Math.min(pos.getZ() + 1.0D, itemPos.z));
        double snapX = pos.getX() + 0.5D;
        double snapZ = pos.getZ() + 0.5D;
        if (dir.getStepX() != 0) {
            snapX = x;
        }
        if (dir.getStepZ() != 0) {
            snapZ = z;
        }
        return new Vec3(snapX, pos.getY() + 0.25D, snapZ);
    }

    private static Direction travelDirection(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
    }
}
