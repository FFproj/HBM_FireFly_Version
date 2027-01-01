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
import org.ffp.hbm1201machine.common.blockentity.GeneratorBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import com.fireflytech.core.common.util.ItemDrops;

/**
 * Combustion generator. Right-click with any furnace fuel to insert it; right-click empty-handed
 * to read the buffer and remaining burn time. Energy is drained by an adjacent {@code cable}.
 */
public class GeneratorBlock extends BaseEntityBlock {

    public GeneratorBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GeneratorBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.GENERATOR.get(), GeneratorBlockEntity::tick);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        // The fuel slot is now an inventory; drop it so breaking the block cannot void fuel.
        if (blockEntity instanceof GeneratorBlockEntity gen) {
            ItemDrops.dropAll(level, pos, gen.inventory());
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);

        if (level.getBlockEntity(pos) instanceof GeneratorBlockEntity gen) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                if (gen.tryInsertFuel(held)) {
                    player.displayClientMessage(Component.translatable("message.hbm1201machine.generator.fuel_inserted"), false);
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(Component.translatable("message.hbm1201machine.generator.not_fuel"), false);
            } else {
                player.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.energy_burn", gen.getEnergyStored(),
                    gen.getMaxEnergyStored(), gen.getBurnTicks()), false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
