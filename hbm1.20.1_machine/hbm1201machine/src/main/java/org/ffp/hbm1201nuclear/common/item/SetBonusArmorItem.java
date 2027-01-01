package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ArmorFSB}: the chestplate applies the set's potion effects while the whole set
 * (same {@link ArmorMaterial}) is worn. The other pieces carry the same list but never apply it,
 * matching the old chestplate-only logic.
 *
 * <p>Only the data part of the old class is ported: no geiger sound, custom step sounds, hidden
 * parts or powered/fueled variants.</p>
 */
public class SetBonusArmorItem extends LegacyArmorItem {

    private final List<MobEffectInstance> effects;
    private final boolean noHelmet;
    private final boolean fallGuard;

    public SetBonusArmorItem(ArmorMaterial material, Type type, Properties properties,
                             @Nullable String armorTexture, boolean noHelmet, boolean fallGuard,
                             MobEffectInstance... effects) {
        super(material, type, properties, armorTexture);
        this.effects = List.of(effects);
        this.noHelmet = noHelmet;
        this.fallGuard = fallGuard;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot,
                              boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (getType() != Type.CHESTPLATE) return;
        if (!hasFullSet(player)) return;

        for (MobEffectInstance effect : effects) {
            player.addEffect(new MobEffectInstance(effect.getEffect(),
                effect.getDuration(), effect.getAmplifier(), true, false, false));
        }

        if (fallGuard && player.getDeltaMovement().y < -0.25D) {
            player.setDeltaMovement(player.getDeltaMovement().x, -0.25D,
                player.getDeltaMovement().z);
            player.fallDistance = 0.0F;
        }
    }

    /** Old {@code ArmorFSB.isArmorEnabled}; powered suits override it with "has charge". */
    protected boolean isPieceEnabled(ItemStack stack) {
        return true;
    }

    public boolean hasFullSet(Player player) {
        if (!noHelmet && !wearsSetPiece(player, EquipmentSlot.HEAD)) return false;
        return wearsSetPiece(player, EquipmentSlot.CHEST)
            && wearsSetPiece(player, EquipmentSlot.LEGS)
            && wearsSetPiece(player, EquipmentSlot.FEET);
    }

    private boolean wearsSetPiece(Player player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        return stack.getItem() instanceof ArmorItem armor
            && armor.getMaterial() == getMaterial()
            && isPieceEnabled(stack);
    }
}
