package org.ffp.hbm1201nuclear.common.item.mods;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code ItemModInsert}: a kevlar/plate insert that scales incoming damage and wears out.
 *
 * <p>Durability lives on the stored mod stack; when it breaks the slot empties.</p>
 */
public class InsertModItem extends ArmorModItem {

    private final float damageMod;
    private final float projectileMod;
    private final float explosionMod;
    private final float speed;
    private final boolean polonium;
    private final boolean era;

    public InsertModItem(int durability, float damageMod, float projectileMod,
                         float explosionMod, float speed, boolean polonium, boolean era) {
        super(properties(durability), ArmorModType.KEVLAR, false, true, false, false);
        this.damageMod = damageMod;
        this.projectileMod = projectileMod;
        this.explosionMod = explosionMod;
        this.speed = speed;
        this.polonium = polonium;
        this.era = era;
    }

    /** Built in a helper so the super() arguments hold no inline new (devmonitor trap). */
    private static net.minecraft.world.item.Item.Properties properties(int durability) {
        return new net.minecraft.world.item.Item.Properties().stacksTo(1).durability(durability);
    }

    @Override
    public void modDamage(LivingHurtEvent event, ItemStack armor) {
        event.setAmount(event.getAmount() * damageMod);
        if (event.getSource().is(DamageTypeTags.IS_PROJECTILE)) {
            event.setAmount(event.getAmount() * projectileMod);
        }
        if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.setAmount(event.getAmount() * explosionMod);
        }

        ItemStack insert = ArmorModHandler.modOf(armor, ArmorModType.KEVLAR);
        if (insert.isEmpty()) return;
        insert.setDamageValue(insert.getDamageValue() + 1);

        if (era && !event.getEntity().level().isClientSide) {
            event.getEntity().level().explode(null,
                event.getEntity().getX(), event.getEntity().getY() + event.getEntity().getBbHeight()
                    * 0.5D, event.getEntity().getZ(),
                0.05F, false, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
        }

        if (insert.getDamageValue() >= insert.getMaxDamage()) {
            ArmorModHandler.removeMod(armor, ArmorModType.KEVLAR.index());
        } else {
            ArmorModHandler.applyMod(armor, insert);
        }
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        // Old polonium insert: +100 RAD every tick while worn.
        if (polonium && !entity.level().isClientSide) {
            RadiationSystem.addDose(entity, 100.0D);
        }
    }

    @Override
    public void applyAttributes(Player player, ItemStack armor, int armorSlot) {
        if (speed == 1.0F) return;
        ArmorModHandler.addModifier(player, Attributes.MOVEMENT_SPEED, armorSlot,
            "NTM Armor Mod Insert", speed, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        List<Component> lines = new ArrayList<>();
        if (damageMod != 1.0F) {
            lines.add(Component.translatable("tooltip.hbm1201nuclear.armor_mod.insert.damage",
                damageMod < 1.0F ? "-" : "+", Math.abs(Math.round((1.0F - damageMod) * 100)))
                .withStyle(ChatFormatting.RED));
        }
        if (projectileMod != 1.0F) {
            lines.add(Component.translatable("tooltip.hbm1201nuclear.armor_mod.insert.projectile",
                Math.round((1.0F - projectileMod) * 100)).withStyle(ChatFormatting.YELLOW));
        }
        if (explosionMod != 1.0F) {
            lines.add(Component.translatable("tooltip.hbm1201nuclear.armor_mod.insert.explosion",
                Math.round((1.0F - explosionMod) * 100)).withStyle(ChatFormatting.YELLOW));
        }
        if (speed != 1.0F) {
            lines.add(Component.translatable("tooltip.hbm1201nuclear.armor_mod.insert.speed",
                Math.round((1.0F - speed) * 100)).withStyle(ChatFormatting.BLUE));
        }
        if (polonium) {
            lines.add(Component.literal("+100 RAD/s").withStyle(ChatFormatting.DARK_RED));
        }
        lines.add(Component.translatable("tooltip.hbm1201nuclear.armor_mod.insert.durability",
            mod.getMaxDamage() - mod.getDamageValue(), mod.getMaxDamage())
            .withStyle(ChatFormatting.GRAY));
        return lines;
    }
}
