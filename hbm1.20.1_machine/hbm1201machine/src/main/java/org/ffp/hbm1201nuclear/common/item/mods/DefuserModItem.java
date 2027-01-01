package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModDefuser} (defuser_gold): keeps creepers within 5 blocks from swelling.
 *
 * <p>The old handler also removed the swell AI and dropped a safety fuse; without that item the
 * port simply resets the swell timer, which prevents the explosion for as long as the mod is
 * worn.</p>
 */
public class DefuserModItem extends ArmorModItem {

    public DefuserModItem() {
        super(ArmorModType.EXTRA, true, true, true, true);
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide) return;
        if (entity.tickCount % 20 != 0) return;
        List<Creeper> creepers = entity.level().getEntitiesOfClass(Creeper.class,
            entity.getBoundingBox().inflate(5.0D));
        for (Creeper creeper : creepers) {
            creeper.setSwellDir(-1);
        }
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.defuser")
            .withStyle(ChatFormatting.YELLOW));
    }
}
