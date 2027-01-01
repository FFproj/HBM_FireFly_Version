package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.block.IBomb;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemDetonator}: shift-right-click a block to store its position in the item's NBT,
 * then right-click to call {@link IBomb#explode} at that position. Right-clicking a bomb block
 * without sneaking still opens the block's own GUI (the item returns {@code PASS}).
 */
public class DetonatorItem extends Item {

    private static final String X = "x";
    private static final String Y = "y";
    private static final String Z = "z";

    public DetonatorItem() {
        super(properties());
    }

    /** Extracted so the super() argument holds no inline new (devmonitor verifier trap). */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        CompoundTag tag = context.getItemInHand().getOrCreateTag();
        tag.putInt(X, pos.getX());
        tag.putInt(Y, pos.getY());
        tag.putInt(Z, pos.getZ());

        Level level = context.getLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BOOP.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
        if (!level.isClientSide) {
            player.displayClientMessage(prefix(context.getItemInHand()).append(
                Component.translatable("item.hbm1201nuclear.detonator.position_set")
                    .withStyle(ChatFormatting.GREEN)), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getTag();

        if (tag == null || !tag.contains(X)) {
            if (!level.isClientSide) {
                player.displayClientMessage(prefix(stack).append(
                    Component.translatable("item.hbm1201nuclear.detonator.no_position")
                        .withStyle(ChatFormatting.RED)), false);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);

        BlockPos pos = new BlockPos(tag.getInt(X), tag.getInt(Y), tag.getInt(Z));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BLEEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        IBomb.BombReturnCode code;
        // Old getBlock() loaded the chunk implicitly; keep the "unloaded" branch explicit here so
        // the item never forces a synchronous chunk load.
        if (level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof IBomb bomb) {
            code = bomb.explode(level, pos);
        } else {
            code = IBomb.BombReturnCode.ERROR_NO_BOMB;
        }

        ChatFormatting color = code.wasSuccessful() ? ChatFormatting.YELLOW : ChatFormatting.RED;
        player.displayClientMessage(prefix(stack).append(
            Component.translatable(code.translationKey()).withStyle(color)), false);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator.tooltip.set"));
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator.tooltip.detonate"));

        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(X)) {
            tooltip.add(Component.translatable("item.hbm1201nuclear.detonator.no_position")
                .withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("item.hbm1201nuclear.detonator.linked",
                    tag.getInt(X), tag.getInt(Y), tag.getInt(Z))
                .withStyle(ChatFormatting.YELLOW));
        }
    }

    /** Old {@code ChatBuilder} prefix: {@code [<item name>] } in dark aqua. */
    private static MutableComponent prefix(ItemStack stack) {
        return Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
            .append(stack.getHoverName().copy().withStyle(ChatFormatting.DARK_AQUA))
            .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA));
    }
}
