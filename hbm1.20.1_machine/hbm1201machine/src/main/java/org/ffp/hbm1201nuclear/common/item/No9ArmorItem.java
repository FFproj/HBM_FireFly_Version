package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;

/**
 * Old {@code ArmorNo9}: the mining helmet's lamp follows the HUD toggle ({@code V}).
 *
 * <p>The server writes {@code isOn} into the helmet's NBT (old piggybacked the same flag so other
 * players see the flame) and plays the old ignite/fizz sounds; the OBJ renderer shows the
 * {@code Flame} group while the flag is set.</p>
 */
public class No9ArmorItem extends DamageThresholdArmorItem {

    public static final String NBT_ON = "isOn";

    public No9ArmorItem(ArmorMaterial material, Properties properties, float threshold) {
        super(material, Type.HELMET, properties, null, threshold, false, false);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot,
                              boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!(entity instanceof Player player)) return;
        if (player.getItemBySlot(EquipmentSlot.HEAD) != stack) return;
        if (level.isClientSide) return;

        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null) return;
        boolean on = props.hudEnabled();
        boolean was = stack.hasTag() && stack.getTag().getBoolean(NBT_ON);
        if (on == was) return;

        stack.getOrCreateTag().putBoolean(NBT_ON, on);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            on ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH,
            SoundSource.PLAYERS, 1.0F, on ? 1.5F : 2.0F);
    }
}
