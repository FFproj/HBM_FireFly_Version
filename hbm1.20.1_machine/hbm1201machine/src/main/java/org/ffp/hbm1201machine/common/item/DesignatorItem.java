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
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemDesingator} (registered as {@code designator}): right-click a block to store its
 * X/Z as the Soyuz cargo drop target. The launcher reads {@code xCoord}/{@code zCoord} straight out
 * of the designator stack in its slot 1, so this is the only in-game way to aim cargo mode.
 *
 * <p>The old item ignored launch pads (they open their own GUI); the port has no missile pad, so
 * every block click is accepted.
 */
public class DesignatorItem extends Item {

    public static final String X = "xCoord";
    public static final String Z = "zCoord";

    public DesignatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos pos = context.getClickedPos();
        CompoundTag tag = context.getItemInHand().getOrCreateTag();
        tag.putInt(X, pos.getX());
        tag.putInt(Z, pos.getZ());

        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.TECH_BLEEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            player.displayClientMessage(
                Component.translatable("tooltip.hbm1201machine.designator.set"), false);
        }
        player.swing(context.getHand());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** True when the stack already carries a target (old {@code IDesignatorItem#isReady}). */
    public static boolean isReady(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasTag()
            && stack.getTag().contains(X) && stack.getTag().contains(Z);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(X) && tag.contains(Z)) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.designator.target"));
            tooltip.add(Component.literal(ChatFormatting.GRAY + "X: " + tag.getInt(X)));
            tooltip.add(Component.literal(ChatFormatting.GRAY + "Z: " + tag.getInt(Z)));
        } else {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.designator.none"));
        }
    }
}
