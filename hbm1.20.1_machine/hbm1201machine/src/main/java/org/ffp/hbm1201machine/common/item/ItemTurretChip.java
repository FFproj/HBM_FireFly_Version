package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code ItemTurretBiometry}: the turret AI chip. Right-clicking records the player's name;
 * a turret with the chip in slot 0 ignores every whitelisted player (and custom-named entity).
 */
public class ItemTurretChip extends Item {

    public static final String COUNT_TAG = "playercount";
    public static final String NAME_TAG = "player_";

    public ItemTurretChip(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            addName(stack, player.getGameProfile().getName());
            player.displayClientMessage(Component.translatable("message.hbm1201machine.turret_chip.player_data"), false);
            level.playSound(null, player.blockPosition(), ModSounds.TECH_BLEEP.get(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        List<String> names = getNames(stack);
        if (names.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.turret_chip.empty")
                .withStyle(ChatFormatting.GRAY));
            return;
        }
        for (String name : names) {
            tooltip.add(Component.literal(name).withStyle(ChatFormatting.AQUA));
        }
    }

    /** Whitelisted names; empty when the chip has none. */
    public static List<String> getNames(ItemStack stack) {
        List<String> names = new ArrayList<>();
        CompoundTag tag = stack.getTag();
        if (tag == null) return names;
        int count = tag.getInt(COUNT_TAG);
        for (int i = 0; i < count; i++) {
            String name = tag.getString(NAME_TAG + i);
            if (!name.isEmpty()) names.add(name);
        }
        return names;
    }

    public static void addName(ItemStack stack, String name) {
        if (name == null || name.isEmpty()) return;
        List<String> names = getNames(stack);
        if (names.contains(name)) return;
        names.add(name);
        writeNames(stack, names);
    }

    public static void clearNames(ItemStack stack) {
        writeNames(stack, List.of());
    }

    /** Removes one whitelisted name; used by the ROR {@code removewhitelist} function. */
    public static void removeName(ItemStack stack, String name) {
        List<String> names = getNames(stack);
        if (names.remove(name)) {
            writeNames(stack, names);
        }
    }

    private static void writeNames(ItemStack stack, List<String> names) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(COUNT_TAG, names.size());
        for (int i = 0; i < names.size(); i++) {
            tag.putString(NAME_TAG + i, names.get(i));
        }
    }
}
