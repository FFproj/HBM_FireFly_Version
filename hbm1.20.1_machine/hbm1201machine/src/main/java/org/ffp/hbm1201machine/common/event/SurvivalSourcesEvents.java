package org.ffp.hbm1201machine.common.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.entity.NuclearCreeper;

/**
 * 1089: remaining 1.7/CE mob-loot survival sources.
 *
 * <ul>
 *   <li>nuclear creeper drops {@code coin_creeper} with a 1-in-3 chance (1.7
 *       {@code EntityCreeperNuclear#dropFewItems});</li>
 *   <li>any hostile mob killed by a player drops {@code heart_piece} with a 1-in-1000 chance
 *       (1.7 {@code onEntityDeath} / CE {@code ArmorModEvents});</li>
 *   <li>the other rare pieces ({@code egg_glyphid}, {@code morning_glory}, {@code coin_maskman},
 *       {@code coin_worm}) come from vanilla chest loot through the global loot modifiers added
 *       by {@code gen_survival_sources_1089.mjs}.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SurvivalSourcesEvents {

    private SurvivalSourcesEvents() {}

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        if (entity instanceof NuclearCreeper && entity.getRandom().nextInt(3) == 0) {
            addDrop(event, "hbm1201resource", "coin_creeper");
        }

        Entity killer = event.getSource().getEntity();
        if (entity instanceof Enemy && killer instanceof Player
            && entity.getRandom().nextInt(1000) == 0) {
            addDrop(event, "hbm1201nuclear", "heart_piece");
        }
    }

    private static void addDrop(LivingDropsEvent event, String namespace, String path) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(namespace, path));
        if (item == null) return;
        LivingEntity entity = event.getEntity();
        ItemEntity drop = new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
            new ItemStack(item));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }
}
