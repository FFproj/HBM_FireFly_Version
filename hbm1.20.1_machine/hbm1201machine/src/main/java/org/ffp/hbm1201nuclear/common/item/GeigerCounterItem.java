package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.radiation.RadiationSystem;
import org.ffp.hbm1201machine.common.init.ModSounds;
import com.fireflytech.core.common.radiation.RadiationBuffer;

/**
 * Handheld geiger counter, ported from old {@code ItemGeigerCounter#onItemRightClick} /
 * {@code ContaminationUtil.printGeigerData}: right-click prints the old four-line report.
 *
 * <ul>
 *   <li>{@code Chunk radiation} — the live chunk field, in RAD/s;</li>
 *   <li>{@code Environmental} — the {@link RadiationBuffer}: the raw radiation received during
 *       the last second (field + carried hazards, before armor attenuation). This is the value the
 *       HUD and the dosimeter also show;</li>
 *   <li>{@code Player radiation} — the accumulated dose, in RAD;</li>
 *   <li>{@code Player resistance} — attenuation as a percentage plus the raw coefficient.</li>
 * </ul>
 *
 * <p>Colours match the old thresholds, and the old {@code hbm:item.techBoop} plays on use.</p>
 */
public class GeigerCounterItem extends Item {

    public GeigerCounterItem() {
        super(properties());
    }

    /** Extracted so the constructor's super() argument holds no inline {@code new} (see devmonitor note). */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        double chunk = floor1(RadiationSystem.doseRate(level, player.blockPosition()));
        double env = floor1(RadiationBuffer.get(player));
        double dose = floor1(RadiationSystem.dose(player));
        double coefficient = Math.round(HazmatRegistry.resistance(player) * 100.0D) / 100.0D;
        double protection = Math.round((1.0D - HazmatRegistry.attenuation(player)) * 10000.0D) / 100.0D;

        // Old ItemGeigerCounter#onItemRightClick: world.playSoundAtEntity(player, "hbm:item.techBoop").
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BOOP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        player.sendSystemMessage(Component.translatable("tooltip.hbm1201nuclear.geiger.title")
            .withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.translatable("tooltip.hbm1201nuclear.geiger.chunk",
            oneDecimal(chunk))
            .withStyle(radColour(chunk)));
        player.sendSystemMessage(Component.translatable("tooltip.hbm1201nuclear.geiger.environmental",
            oneDecimal(env))
            .withStyle(radColour(env)));
        player.sendSystemMessage(Component.translatable("tooltip.hbm1201nuclear.geiger.player", oneDecimal(dose))
            .withStyle(doseColour(dose)));
        player.sendSystemMessage(Component.translatable("tooltip.hbm1201nuclear.geiger.resistance",
                twoDecimals(protection), twoDecimals(coefficient))
            .withStyle(coefficient > 0.0D ? ChatFormatting.GREEN : ChatFormatting.WHITE));
        return InteractionResultHolder.success(stack);
    }

    /** Old {@code (int)(x * 10) / 10D} truncation before formatting. */
    private static double floor1(double value) {
        return Math.floor(value * 10.0D) / 10.0D;
    }

    private static String oneDecimal(double value) {
        return String.format("%.1f", value);
    }

    private static String twoDecimals(double value) {
        return String.format("%.2f", value);
    }

    /** Old {@code getPreffixFromRad}. */
    private static ChatFormatting radColour(double rads) {
        if (rads == 0.0D) return ChatFormatting.GREEN;
        if (rads < 1.0D) return ChatFormatting.YELLOW;
        if (rads < 10.0D) return ChatFormatting.GOLD;
        if (rads < 100.0D) return ChatFormatting.RED;
        if (rads < 1000.0D) return ChatFormatting.DARK_RED;
        return ChatFormatting.DARK_GRAY;
    }

    /** Old dose colours in {@code printGeigerData}. */
    private static ChatFormatting doseColour(double dose) {
        if (dose < 200.0D) return ChatFormatting.GREEN;
        if (dose < 400.0D) return ChatFormatting.YELLOW;
        if (dose < 600.0D) return ChatFormatting.GOLD;
        if (dose < 800.0D) return ChatFormatting.RED;
        if (dose < 1000.0D) return ChatFormatting.DARK_RED;
        return ChatFormatting.DARK_GRAY;
    }
}
