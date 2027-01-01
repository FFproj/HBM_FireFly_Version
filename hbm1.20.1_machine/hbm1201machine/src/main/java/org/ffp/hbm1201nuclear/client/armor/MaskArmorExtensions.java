package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Client extension for {@code GasMaskItem} / {@code LegacyArmorItem}: swaps in the ported gas-mask,
 * M65 or goggles model for the helmet slot. Items without a custom model fall back to the vanilla
 * armour model (asbestos, schrabidium, euphemium use armour layer textures).
 */
public final class MaskArmorExtensions implements IClientItemExtensions {

    public static final MaskArmorExtensions INSTANCE = new MaskArmorExtensions();

    private MaskArmorExtensions() {}

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                  EquipmentSlot slot,
                                                  HumanoidModel<?> original) {
        // Old OBJ power suits cover every slot; the masks are helmet-only.
        HumanoidModel<?> objSuit = ObjArmorLayers.modelFor(stack, slot);
        if (objSuit != null) return objSuit;
        if (slot != EquipmentSlot.HEAD) return original;

        // Old ItemModGasmask.modRender: an attached mask draws the M65 model over the helmet.
        var attachment = org.ffp.hbm1201nuclear.common.item.mods.GasMaskAttachmentModItem
            .attachmentOf(stack);
        if (attachment != null) {
            var modStack = org.ffp.hbm1201nuclear.common.item.mods.GasMaskAttachmentModItem
                .attachmentStackOf(stack);
            M65Model mask = MaskArmorLayers.attachmentMask(attachment.mono());
            mask.setFilterVisible(!attachment.filter(modStack).isEmpty());
            return mask;
        }

        HumanoidModel<?> model = MaskArmorLayers.modelFor(stack);
        return model == null ? original : model;
    }
}
