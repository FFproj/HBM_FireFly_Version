package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModSounds;
import com.fireflytech.core.common.radiation.RadiationBuffer;

/**
 * Old {@code ItemDosimeter}: right-click prints the environmental radiation buffer
 * ({@code HbmLivingProps.getRadBuf}, the raw amount received during the last second), capped at
 * 3.6 RAD/s with a {@code >} prefix above it. The buffer — not the live chunk field — is what the
 * HUD and the geiger counter also report, so all three read the same number.
 */
public class DosimeterItem extends Item {

    /** Old {@code printDosimeterData} display cap. */
    private static final double DISPLAY_LIMIT = 3.6D;

    public DosimeterItem() {
        super(properties());
    }

    /** Extracted so the constructor's super() argument holds no inline new (devmonitor trap). */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        double env = RadiationBuffer.get(player);
        boolean capped = env > DISPLAY_LIMIT;
        if (capped) env = DISPLAY_LIMIT;
        // Old ItemDosimeter#onItemRightClick: world.playSoundAtEntity(player, NTMSounds.TECH_BOOP).
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.TECH_BOOP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(Component.literal(String.format(
            "☢ Dosimeter: %s%.1f RAD/s", capped ? ">" : "", env)), false);
        return InteractionResultHolder.success(stack);
    }
}
