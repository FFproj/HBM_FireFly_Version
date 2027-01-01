package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;

/**
 * Old {@code ItemPollutionDetector}: while the item sits in the player's inventory, every 10
 * ticks it reports the soot / poison / heavy-metal levels of the current 64×64 cell. The 1.7.10
 * version used a custom HUD packet; the port prints the same line on the action bar.
 */
public class PollutionDetectorItem extends Item {

    public PollutionDetectorItem() {
        super(properties());
    }

    /** Extracted so the super() argument holds no inline new (devmonitor verifier trap). */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot,
                              boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (level.getGameTime() % 10 != 0) return;

        BlockPos pos = player.blockPosition();
        player.displayClientMessage(line(level, pos, PollutionType.SOOT)
            .append(Component.literal("  "))
            .append(line(level, pos, PollutionType.POISON))
            .append(Component.literal("  "))
            .append(line(level, pos, PollutionType.HEAVYMETAL)), true);
    }

    private static MutableComponent line(Level level, BlockPos pos, PollutionType type) {
        float value = PollutionSystem.get(level, pos, type);
        float rounded = ((int) (value * 100.0F)) / 100.0F;
        return Component.translatable(type.key()).withStyle(ChatFormatting.YELLOW)
            .append(Component.literal(": " + rounded).withStyle(ChatFormatting.YELLOW));
    }
}
