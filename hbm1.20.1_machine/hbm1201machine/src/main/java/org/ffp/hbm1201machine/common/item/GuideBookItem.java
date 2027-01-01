package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.ffp.hbm1201machine.compat.patchouli.PatchouliCompat;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The HBM guide book. The actual content is a Patchouli book
 * ({@code hbm1201machine:guide}); Patchouli is an optional dependency, so the book opens through
 * {@link PatchouliCompat} only when Patchouli is loaded. Without Patchouli the item stays usable
 * and explains what is missing instead of crashing.
 */
public class GuideBookItem extends Item {

    public static final ResourceLocation BOOK_ID =
        new ResourceLocation("hbm1201machine", "guide");

    public GuideBookItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (ModList.get().isLoaded("patchouli")) {
                if (PatchouliCompat.openGuide(serverPlayer, BOOK_ID)) {
                    return InteractionResultHolder.success(stack);
                }
                serverPlayer.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.guide_book.open_failed")
                    .withStyle(ChatFormatting.RED), false);
            } else {
                serverPlayer.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.guide_book.no_patchouli")
                    .withStyle(ChatFormatting.YELLOW), false);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201machine.guide_book")
            .withStyle(ChatFormatting.GRAY));
    }
}
