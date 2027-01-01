package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.RadarLinkablePart;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.machine.behavior.RadarScreenBehavior;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemRadarLinker}: right-click a radar screen (or any
 * {@link IRadarCommandReceiver}) to store its core position in the stack. The radar reads linkers
 * from slots 0..7 (command receivers) and slot 8 (radar screen) to push data every tick.
 */
public class RadarLinkerItem extends Item {

    private static final String X = "posX";
    private static final String Y = "posY";
    private static final String Z = "posZ";

    public RadarLinkerItem(Properties properties) {
        super(properties);
    }

    /**
     * Forge calls this before {@code BlockState.use}; claiming linkable clicks here is what lets
     * the linker bind a launcher frame without the block GUI swallowing the right-click.
     */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        InteractionResult result = useOn(context);
        return result.consumesAction() ? result : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        BlockPos pos = resolveCore(level, context.getClickedPos());
        if (!canLinkAt(level, pos)) return InteractionResult.PASS;
        // The client must agree with the server on consuming the click, otherwise it predicts a
        // GUI open for a target the server links (or vice versa).
        if (level.isClientSide) return InteractionResult.SUCCESS;

        setPosition(context.getItemInHand(), pos);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BLEEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(Component.literal(ChatFormatting.AQUA
            + "[Radar Linker] Set target to " + pos.getX() + ", " + pos.getY() + ", "
            + pos.getZ() + "."), false);
        player.swing(context.getHand());
        return InteractionResult.SUCCESS;
    }

    /** Old {@code CompatExternal.getCoreFromPos}: shell cells resolve to their master. */
    public static BlockPos resolveCore(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachinePartBlockEntity part && part.getMasterPos() != null) {
            return part.getMasterPos();
        }
        if (be instanceof RadarLinkablePart part && part.masterPos() != null) {
            return part.masterPos();
        }
        return pos;
    }

    public static boolean canLinkAt(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachineBlockEntity machine
            && machine.behavior() instanceof RadarScreenBehavior) {
            return true;
        }
        return be instanceof IRadarCommandReceiver;
    }

    /** Old {@code ItemCoordinateBase.getPosition}; {@code null} when no target was set. */
    @Nullable
    public static BlockPos getPosition(ItemStack stack) {
        if (!stack.hasTag()) return null;
        CompoundTag tag = stack.getTag();
        return new BlockPos(tag.getInt(X), tag.getInt(Y), tag.getInt(Z));
    }

    public static void setPosition(ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(X, pos.getX());
        tag.putInt(Y, pos.getY());
        tag.putInt(Z, pos.getZ());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        if (!stack.hasTag()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.radar_linker.none")
                .withStyle(ChatFormatting.RED));
            return;
        }
        CompoundTag tag = stack.getTag();
        tooltip.add(Component.literal("X: " + tag.getInt(X)));
        tooltip.add(Component.literal("Y: " + tag.getInt(Y)));
        tooltip.add(Component.literal("Z: " + tag.getInt(Z)));
    }
}
