package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import org.ffp.hbm1201nuclear.common.effect.DeathMobEffect;
import org.ffp.hbm1201nuclear.common.effect.LeadMobEffect;
import org.ffp.hbm1201nuclear.common.effect.RadAwayMobEffect;
import org.ffp.hbm1201nuclear.common.effect.RadXMobEffect;
import org.ffp.hbm1201nuclear.common.effect.RadiationMobEffect;
import org.ffp.hbm1201nuclear.common.effect.TaintMobEffect;

/**
 * Old {@code HbmPotion} radiation effects, the 1.20.1 counterpart. The icons are resolved from
 * {@code assets/hbm1201nuclear/textures/mob_effect/<name>.png} by registry name.
 *
 * <p>Instances are created with {@code visible = false, showIcon = true}: the effect shows in the
 * status bar (old feedback) but does not spawn vanilla swirl particles, matching the request to
 * keep the screen free of green particle bursts.</p>
 */
public final class ModEffects {

    public static final DeferredRegister<MobEffect> EFFECTS =
        DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, Hbm1201nuclear.MODID);

    public static final RegistryObject<MobEffect> RADIATION =
        EFFECTS.register("radiation", RadiationMobEffect::new);
    public static final RegistryObject<MobEffect> RADAWAY =
        EFFECTS.register("radaway", RadAwayMobEffect::new);
    public static final RegistryObject<MobEffect> RADX =
        EFFECTS.register("radx", RadXMobEffect::new);
    public static final RegistryObject<MobEffect> LEAD =
        EFFECTS.register("lead", LeadMobEffect::new);
    /** Old {@code HbmPotion.death}: visual marker for the "manly" player model. */
    public static final RegistryObject<MobEffect> DEATH =
        EFFECTS.register("death", DeathMobEffect::new);
    /** Old {@code HbmPotion.taint}: periodic taint damage from taint blocks. */
    public static final RegistryObject<MobEffect> TAINT =
        EFFECTS.register("taint", TaintMobEffect::new);

    private ModEffects() {}

    /** Icon only, no swirl particles. */
    public static void giveRadiation(LivingEntity entity, int ticks, int level) {
        entity.addEffect(new MobEffectInstance(RADIATION.get(), ticks, level, false, false, true));
    }

    public static void giveRadAway(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(RADAWAY.get(), ticks, 0, false, false, true));
    }

    public static void giveRadX(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(RADX.get(), ticks, 0, false, false, true));
    }

    /** Old {@code PotionEffect(HbmPotion.death, ticks, 0, true)}: ambient, no gameplay work. */
    public static void giveDeath(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(DEATH.get(), ticks, 0, true, false, true));
    }

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
    }
}
