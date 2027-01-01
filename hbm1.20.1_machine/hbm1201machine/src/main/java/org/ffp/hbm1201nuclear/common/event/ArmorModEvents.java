package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.armor.ArmorModHandler;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;
import org.ffp.hbm1201nuclear.common.item.mods.ObsidianCladdingModItem;

/**
 * Old {@code ModEventHandler} armor-mod hooks:
 * <ul>
 *   <li>{@code modUpdate} every tick for each worn armor's installed mods;</li>
 *   <li>{@code modDamage} from {@code LivingHurtEvent};</li>
 *   <li>attribute modifiers re-applied on a timer (old applied them on equipment change);</li>
 *   <li>installed mod descriptions appended to the armor tooltip.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArmorModEvents {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private ArmorModEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return;

        if (player.tickCount % 10 == 0) {
            ArmorModHandler.refreshAttributes(player);
        }

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!ArmorModHandler.hasMods(armor)) continue;
            for (ItemStack mod : ArmorModHandler.pryMods(armor)) {
                if (mod.getItem() instanceof ArmorModItem modItem) {
                    modItem.modUpdate(player, armor);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack armor = entity.getItemBySlot(slot);
            if (!ArmorModHandler.hasMods(armor)) continue;
            for (ItemStack mod : ArmorModHandler.pryMods(armor)) {
                if (mod.getItem() instanceof ArmorModItem modItem) {
                    modItem.modDamage(event, armor);
                }
            }
        }
    }

    /** Old {@code addDesc}: installed mods are listed under the armor's tooltip. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!ArmorModHandler.hasMods(stack)) return;
        for (ItemStack mod : ArmorModHandler.pryMods(stack)) {
            if (mod.getItem() instanceof ArmorModItem modItem) {
                for (Component line : modItem.describe(mod)) {
                    event.getToolTip().add(Component.literal("  ").append(line));
                }
            }
        }
    }

    /**
     * Old {@code onEntityDeathFirst}: a revive mod in the leggings' extra slot cancels death.
     * Classic revives burn durability; shackles are infinite but add radiation.
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onLivingDeath(
        net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack armor = entity.getItemBySlot(slot);
            if (!ArmorModHandler.hasMods(armor)) continue;
            ItemStack revive = ArmorModHandler.modOf(armor,
                org.ffp.hbm1201nuclear.common.armor.ArmorModType.EXTRA);
            if (!(revive.getItem()
                instanceof org.ffp.hbm1201nuclear.common.item.mods.ReviveModItem mod)) {
                continue;
            }
            if (!mod.canTrigger(entity, revive)) continue;

            int used = mod.consume(revive);
            if (!mod.shackles() && mod.remaining(revive) <= 0) {
                ArmorModHandler.removeMod(armor,
                    org.ffp.hbm1201nuclear.common.armor.ArmorModType.EXTRA.index());
            } else {
                ArmorModHandler.applyMod(armor, revive);
            }
            entity.setHealth(entity.getMaxHealth());
            entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 60, 99,
                true, false, false));
            mod.onTriggered(entity, revive, used);
            event.setCanceled(true);
            return;
        }
    }

    /** Old {@code ItemModObsidian}: dropped armor with this cladding cannot be destroyed. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (event.getEntity() instanceof ItemEntity item
            && ObsidianCladdingModItem.protects(item)) {
            item.setInvulnerable(true);
        }
    }
}
