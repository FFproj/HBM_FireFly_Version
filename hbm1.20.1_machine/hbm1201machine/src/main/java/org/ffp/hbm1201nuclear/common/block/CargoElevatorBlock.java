package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.ffp.hbm1201nuclear.common.blockentity.CargoElevatorBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code BlockCargoElevator}: a 3x3 lift platform. Right-click toggles it between its base
 * and its top; sneak-right-click with another elevator block raises the top. The port uses a
 * 1x1 platform with a height counter (the old version grew a 3x3 column of blocks).
 */
public class CargoElevatorBlock extends BaseEntityBlock {

    public CargoElevatorBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CargoElevatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return level.isClientSide
            ? null
            : createTickerHelper(type, ModBlockEntities.CARGO_ELEVATOR.get(),
                CargoElevatorBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof CargoElevatorBlockEntity elevator)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && held.is(asItem())) {
            elevator.setHeight(elevator.height() + 1);
            if (!player.getAbilities().instabuild) held.shrink(1);
            player.displayClientMessage(Component.literal(
                "Elevator height: " + elevator.height()), true);
            return InteractionResult.CONSUME;
        }
        elevator.toggle();
        player.displayClientMessage(Component.literal(
            "Elevator " + (elevator.targetExtension() > 0 ? "up" : "down")), true);
        return InteractionResult.CONSUME;
    }
}
