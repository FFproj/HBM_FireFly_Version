package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.ResearchReactorBehavior;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemReactorSensor}: right-click a research reactor to store its position; the
 * reactor controller reads the coordinates from this item.
 */
public class ReactorSensorItem extends Item {

    public ReactorSensorItem() {
        super(properties());
    }

    private static Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)
                || !(machine.behavior() instanceof ResearchReactorBehavior)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack stack = context.getItemInHand();
            CompoundTag tag = stack.getOrCreateTag();
            tag.putInt("x", pos.getX());
            tag.putInt("y", pos.getY());
            tag.putInt("z", pos.getZ());
            if (context.getPlayer() instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("message.hbm1201machine.reactor_sensor.position_set")
                    .withStyle(ChatFormatting.GREEN));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        if (stack.hasTag() && stack.getTag().contains("x")) {
            CompoundTag tag = stack.getTag();
            tooltip.add(Component.literal("x: " + tag.getInt("x")
                + "  y: " + tag.getInt("y") + "  z: " + tag.getInt("z")));
        } else {
            tooltip.add(Component.translatable("message.hbm1201machine.reactor_sensor.no_reactor"));
        }
    }
}
