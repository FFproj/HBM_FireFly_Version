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
import org.ffp.hbm1201machine.common.blockentity.CrusherBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import com.fireflytech.core.common.util.ItemDrops;

/**
 * Hand-fed crusher. Right-click with a crushable item (raw ore) to insert it; right-click
 * empty-handed to read the energy buffer and progress. The block entity consumes FE and
 * converts the input to dust (roadmap ② ore -> crush -> smelt). GUI-less for the first
 * version.
 */
public class CrusherBlock extends BaseEntityBlock {

    public CrusherBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrusherBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.CRUSHER.get(), CrusherBlockEntity::tick);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        // Input/output live in slots now; drop them instead of voiding the contents.
        if (blockEntity instanceof CrusherBlockEntity crusher) {
            ItemDrops.dropAll(level, pos, crusher.inventory());
        }
    }

    // BlockBehaviour.use is @Deprecated in official mappings (all base BlockBehaviour hooks are);
    // this is still the correct right-click hook in 1.20.1.
    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);

        if (level.getBlockEntity(pos) instanceof CrusherBlockEntity crusher) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                if (crusher.tryInsert(level, held)) {
                    player.displayClientMessage(Component.translatable("message.hbm1201machine.crusher.inserted"), false);
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(Component.translatable("message.hbm1201machine.crusher.cannot_crush"), false);
            } else {
                player.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.energy_progress", crusher.getEnergyStored(),
                    crusher.getMaxEnergyStored(), crusher.getProgress()), false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
