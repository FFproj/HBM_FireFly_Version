package com.fireflytech.core.common.event;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.api.hazard.HazardEntry;
import com.fireflytech.core.api.hazard.HazardRegistry;
import com.fireflytech.core.api.hazard.HazardType;

import java.util.Locale;

/**
 * Old {@code HazardTypeBase#addHazardInformation}: a hazardous stack shows its trait, level and
 * (for stacks larger than one) the combined level.
 *
 * <p>Radioactive items are ported first — the old mod printed
 * {@code [Radioactive]}, {@code <level>RAD/s} and, for stacks, {@code Stack: <level×size>RAD/s}.
 * The other hazard types can be added the same way once their content is ported.</p>
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class HazardTooltipEvents {

    private HazardTooltipEvents() {}

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        for (HazardEntry entry : HazardRegistry.of(stack)) {
            if (entry.type() != HazardType.RADIATION) continue;
            float level = entry.level(stack, event.getEntity());
            if (level < 1.0E-5F) continue;

            event.getToolTip().add(Component.translatable("trait.fireflytechcore.radioactive")
                .withStyle(ChatFormatting.GREEN));
            event.getToolTip().add(Component.literal(trim(level) + " RAD/s")
                .withStyle(ChatFormatting.YELLOW));
            if (stack.getCount() > 1) {
                event.getToolTip().add(Component.literal(
                        "Stack: " + trim(level * stack.getCount()) + " RAD/s")
                    .withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    /** Old tooltip showed up to three decimals without trailing zeros (e.g. 0.35RAD/s). */
    private static String trim(float value) {
        String text = String.format(Locale.ROOT, "%.3f", value);
        text = text.replaceAll("0+$", "");
        return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
    }
}
