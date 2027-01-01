package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Client extension for {@code JetpackItem}: replaces the chest layer with the old
 * {@code ModelJetPack} boxes. Textures match the old {@code getArmorTexture} paths:
 * red = regular, green = vectored, plain = booster, blue = hover.
 */
public final class JetpackArmorExtensions implements IClientItemExtensions {

    public static final JetpackArmorExtensions INSTANCE = new JetpackArmorExtensions();

    private JetpackArmorExtensions() {}

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                  EquipmentSlot slot,
                                                  HumanoidModel<?> original) {
        if (slot != EquipmentSlot.CHEST) return original;
        return JetpackArmorModel.of(textureFor(stack.getItem()));
    }

    private static ResourceLocation textureFor(Item item) {
        String name;
        if (item == ModItems.JETPACK_FLY.get()) {
            name = "jetpack_red";
        } else if (item == ModItems.JETPACK_VECTOR.get()) {
            name = "jetpack_green";
        } else if (item == ModItems.JETPACK_BOOST.get()) {
            name = "jetpack";
        } else if (item == ModItems.JETPACK_BREAK.get()) {
            name = "jetpack_blue";
        } else {
            name = "jetpack_red";
        }
        return new ResourceLocation(org.ffp.hbm1201nuclear.Hbm1201nuclear.MODID,
            "textures/armor/" + name + ".png");
    }
}
