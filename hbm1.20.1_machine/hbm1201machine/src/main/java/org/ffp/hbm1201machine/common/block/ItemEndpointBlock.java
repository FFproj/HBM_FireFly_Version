package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.ffp.hbm1201machine.common.blockentity.ItemEndpointBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Item endpoint (N1). Place it next to a container and an item pipe. {@code EXTRACT} pulls from
 * the adjacent container into the connected network; {@code INSERT} receives items from it.
 * Right-click toggles the mode (the blockstate is synced, so the texture changes too).
 */
public class ItemEndpointBlock extends BaseEntityBlock {

    public enum Mode implements StringRepresentable {
        EXTRACT("extract"),
        INSERT("insert");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        public Mode next() {
            return this == EXTRACT ? INSERT : EXTRACT;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);

    public ItemEndpointBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.8f));
        registerDefaultState(stateDefinition.any().setValue(MODE, Mode.EXTRACT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MODE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemEndpointBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof ItemEndpointBlockEntity endpoint) endpoint.serverTick();
        };
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        // Safe mode: no endpoint GUI until the dedicated UI phase. Right-click toggles mode.
        BlockState next = state.cycle(MODE);
        level.setBlock(pos, next, 3);
        player.displayClientMessage(Component.translatable(next.getValue(MODE) == Mode.EXTRACT
            ? "message.hbm1201machine.endpoint.extract"
            : "message.hbm1201machine.endpoint.insert"), true);
        return InteractionResult.CONSUME;
    }
}
