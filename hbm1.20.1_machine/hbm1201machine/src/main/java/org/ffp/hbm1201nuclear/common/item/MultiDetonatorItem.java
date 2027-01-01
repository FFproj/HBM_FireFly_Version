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
 * Old {@code ItemMultiDetonator}: link any number of bomb positions, then fire them all at once.
 *
 * <ul>
 *   <li>shift-right-click a block: append its position;</li>
 *   <li>right-click: detonate every linked block that is still a live {@link IBomb};</li>
 *   <li>shift-right-click in the air: clear the list.</li>
 * </ul>
 *
 * <p>The old item stored three int arrays without a dimension; the port keeps that exactly.</p>
 */
public class MultiDetonatorItem extends Item {

    private static final String XS = "xValues";
    private static final String YS = "yValues";
    private static final String ZS = "zValues";

    public MultiDetonatorItem() {
        super(properties());
    }

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;

        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        addLocation(stack, pos);

        Level level = context.getLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BOOP.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
        if (!level.isClientSide) {
            player.displayClientMessage(prefix(stack).append(
                Component.translatable("item.hbm1201nuclear.detonator_multi.position_added")
                    .withStyle(ChatFormatting.GREEN)), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int[] xs = arrays(stack, XS);

        if (xs.length == 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(prefix(stack).append(
                    Component.translatable("item.hbm1201nuclear.detonator.no_position")
                        .withStyle(ChatFormatting.RED)), false);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (player.isShiftKeyDown()) {
            clear(stack);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.TECH_BOOP.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
            if (!level.isClientSide) {
                player.displayClientMessage(prefix(stack).append(
                    Component.translatable("item.hbm1201nuclear.detonator_multi.cleared")
                        .withStyle(ChatFormatting.RED)), false);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);

        int[] result = fire(level, stack);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BLEEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(prefix(stack).append(
            Component.translatable("item.hbm1201nuclear.detonator_multi.triggered",
                    result[0], result[1])
                .withStyle(result[0] > 0 ? ChatFormatting.YELLOW : ChatFormatting.RED)), false);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    /** Fires every linked block; returns {@code {success, total}}. Server side only. */
    public static int[] fire(Level level, ItemStack stack) {
        int[] xs = arrays(stack, XS);
        int[] ys = arrays(stack, YS);
        int[] zs = arrays(stack, ZS);
        int total = Math.min(xs.length, Math.min(ys.length, zs.length));
        int success = 0;
        for (int i = 0; i < total; i++) {
            BlockPos pos = new BlockPos(xs[i], ys[i], zs[i]);
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockState(pos).getBlock() instanceof IBomb bomb
                && bomb.explode(level, pos).wasSuccessful()) {
                success++;
            }
        }
        return new int[] {success, total};
    }

    public static void clear(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putIntArray(XS, new int[0]);
        tag.putIntArray(YS, new int[0]);
        tag.putIntArray(ZS, new int[0]);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator_multi.tooltip.add"));
        tooltip.add(Component.translatable(
            "item.hbm1201nuclear.detonator_multi.tooltip.detonate"));
        tooltip.add(Component.translatable("item.hbm1201nuclear.detonator_multi.tooltip.clear"));

        int[] xs = arrays(stack, XS);
        int[] ys = arrays(stack, YS);
        int[] zs = arrays(stack, ZS);
        int total = Math.min(xs.length, Math.min(ys.length, zs.length));
        if (total == 0) {
            tooltip.add(Component.translatable("item.hbm1201nuclear.detonator.no_position")
                .withStyle(ChatFormatting.RED));
            return;
        }
        for (int i = 0; i < total; i++) {
            tooltip.add(Component.literal(xs[i] + " / " + ys[i] + " / " + zs[i])
                .withStyle(ChatFormatting.YELLOW));
        }
    }

    // --- helpers (also used by the self-test) ---------------------------------

    public static void addLocation(ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putIntArray(XS, append(arrays(stack, XS), pos.getX()));
        tag.putIntArray(YS, append(arrays(stack, YS), pos.getY()));
        tag.putIntArray(ZS, append(arrays(stack, ZS), pos.getZ()));
    }

    public static int[] arrays(ItemStack stack, String key) {
        CompoundTag tag = stack.getTag();
        return tag == null ? new int[0] : tag.getIntArray(key);
    }

    private static int[] append(int[] values, int value) {
        int[] result = new int[values.length + 1];
        System.arraycopy(values, 0, result, 0, values.length);
        result[values.length] = value;
        return result;
    }

    private static MutableComponent prefix(ItemStack stack) {
        return Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
            .append(stack.getHoverName().copy().withStyle(ChatFormatting.DARK_AQUA))
            .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA));
    }
}
