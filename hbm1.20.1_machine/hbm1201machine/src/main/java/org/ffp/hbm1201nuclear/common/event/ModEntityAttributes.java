package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.entity.GlowingOneEntity;
import org.ffp.hbm1201nuclear.common.entity.NuclearCreeper;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

/** Default attributes for the nuclear module's living entities. */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntityAttributes {

    private ModEntityAttributes() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.NUCLEAR_CREEPER.get(), NuclearCreeper.createAttributes().build());
        event.put(ModEntities.GLOWING_ONE.get(), GlowingOneEntity.createAttributes().build());
        event.put(ModEntities.WILDFIRE_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(ModEntities.SA328_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(ModEntities.WILDFIRE_PHANTOM.get(), phantomAttributes().build());
        event.put(ModEntities.SA328_PHANTOM.get(), phantomAttributes().build());
    }

    /** 1.20.1 Phantom has no public createAttributes(); mirror the vanilla stat block. */
    private static AttributeSupplier.Builder phantomAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.FLYING_SPEED, 0.6D)
            .add(Attributes.MOVEMENT_SPEED, 0.3D)
            .add(Attributes.ATTACK_DAMAGE, 2.0D)
            .add(Attributes.FOLLOW_RANGE, 64.0D);
    }
}
