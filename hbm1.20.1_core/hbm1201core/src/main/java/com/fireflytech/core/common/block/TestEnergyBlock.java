package com.fireflytech.core.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import com.fireflytech.core.common.blockentity.TestEnergyBlockEntity;
import com.fireflytech.core.common.init.ModBlockEntities;

/**
 * Test block that verifies the native-FE energy path end-to-end: generates a small
 * amount of FE per tick and reports its buffer on right-click. Not shipped content —
 * a compile/load verification aid.
 */
public class TestEnergyBlock extends BaseEntityBlock {

    public TestEnergyBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TestEnergyBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.TEST_ENERGY.get(), TestEnergyBlockEntity::tick);
    }

    // BlockBehaviour.use is @Deprecated in the official mappings (all base BlockBehaviour
    // hooks are); this is still the correct right-click hook in 1.20.1.
    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TestEnergyBlockEntity be) {
            player.displayClientMessage(
                Component.literal("Energy: " + be.getEnergyStored() + " / " + be.getMaxEnergyStored() + " FE"), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
