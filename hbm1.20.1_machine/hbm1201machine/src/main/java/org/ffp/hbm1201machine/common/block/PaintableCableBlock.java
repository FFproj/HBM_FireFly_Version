package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.energy.CableTier;
import org.ffp.hbm1201machine.common.blockentity.PaintableCableBlockEntity;

/** Old {@code red_cable_paintable}: a full-cube cable dressed as another full block. */
public final class PaintableCableBlock extends CableBlock {

    public PaintableCableBlock() {
        super(CableTier.LV);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PaintableCableBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (level.getBlockEntity(pos) instanceof PaintableCableBlockEntity cable) {
            if (player.isShiftKeyDown() && held.isEmpty()) {
                if (!level.isClientSide) cable.setPaint(null);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (held.getItem() instanceof BlockItem item
                && item.getBlock().defaultBlockState().canOcclude()
                && cable.paint() == null) {
                if (!level.isClientSide) cable.setPaint(item.getBlock().defaultBlockState());
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.use(state, level, pos, player, hand, hit);
    }
}
