package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201machine.common.blockentity.SlagBlockEntity;
import org.ffp.hbm1201resource.common.item.ScrapItem;
import org.jetbrains.annotations.Nullable;

/**
 * Dynamic molten slag pool, ported from {@code BlockDynamicSlag}. Height follows the stored
 * amount; the block entity flows down/spreads. Breaking it returns foundry scrap.
 */
public class SlagBlock extends Block implements EntityBlock {

    public SlagBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .noOcclusion());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SlagBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof SlagBlockEntity slag && lvl.getGameTime() % 5L == 0L) {
                slag.flow();
            }
        };
    }

    private static VoxelShape shapeAt(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SlagBlockEntity slag && slag.amount() > 0) {
            double height = Math.max(0.05D,
                Math.min(1.0D, (double) slag.amount() / SlagBlockEntity.MAX_AMOUNT));
            return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, height, 1.0D);
        }
        return Shapes.block();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapeAt(level, pos);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext ctx) {
        return shapeAt(level, pos);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!level.isClientSide && blockEntity instanceof SlagBlockEntity slag
            && slag.material() != null && slag.amount() > 0) {
            ItemStack scrap = ScrapItem.create(new MaterialStack(slag.material(), slag.amount()), false);
            popResource(level, pos, scrap);
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }
}
