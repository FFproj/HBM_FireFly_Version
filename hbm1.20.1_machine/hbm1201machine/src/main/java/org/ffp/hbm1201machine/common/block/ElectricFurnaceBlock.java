package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.ffp.hbm1201machine.common.blockentity.ElectricFurnaceBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import com.fireflytech.core.common.util.ItemDrops;

/**
 * Electric furnace. Right-click with a smeltable item to insert it; right-click empty-handed to
 * read the buffer and progress. Consumes FE from an adjacent {@code cable}.
 */
public class ElectricFurnaceBlock extends BaseEntityBlock {

    public ElectricFurnaceBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectricFurnaceBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.ELECTRIC_FURNACE.get(), ElectricFurnaceBlockEntity::tick);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        // Input/output live in slots now; drop them instead of voiding the contents.
        if (blockEntity instanceof ElectricFurnaceBlockEntity furnace) {
            ItemDrops.dropAll(level, pos, furnace.inventory());
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);

        if (level.getBlockEntity(pos) instanceof ElectricFurnaceBlockEntity furnace) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                if (furnace.tryInsert(level, held)) {
                    player.displayClientMessage(Component.translatable("message.hbm1201machine.electric_furnace.inserted"), false);
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(Component.translatable("message.hbm1201machine.electric_furnace.cannot_smelt"), false);
            } else {
                player.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.energy_progress", furnace.getEnergyStored(),
                    furnace.getMaxEnergyStored(), furnace.getProgress()), false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
