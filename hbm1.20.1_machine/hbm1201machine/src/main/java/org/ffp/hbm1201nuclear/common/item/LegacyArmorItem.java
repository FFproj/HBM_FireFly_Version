package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.ffp.hbm1201nuclear.client.armor.MaskArmorExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Old {@code ItemArmor} subclasses chose their layer texture per item instead of per material.
 * Forge 1.20.1 resolves the material name, which cannot express "helmet uses a different PNG than
 * the chest piece", so this item carries an explicit layer-1 path.
 */
public class LegacyArmorItem extends ArmorItem {

    private final String armorTexture;

    public LegacyArmorItem(ArmorMaterial material, Type type,
                           Properties properties, @Nullable String armorTexture) {
        super(material, type, properties);
        this.armorTexture = armorTexture;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        if (armorTexture != null) return armorTexture;
        return super.getArmorTexture(stack, entity, slot, type);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(MaskArmorExtensions.INSTANCE);
    }
}
