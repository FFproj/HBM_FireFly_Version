package com.fireflytech.core.common.pollution;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;

/**
 * Old {@code PollutionHandler} spawn hook: hostile mobs spawned inside heavy soot get buffed.
 * Also drives the old {@code EntityEffectHandler} poison / lead / soot-cough checks.
 * Kept in core so the default pollution system is complete without a content module.
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PollutionEvents {

    private PollutionEvents() {}

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        PollutionDefaults.buffMob(event.getEntity());
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        PollutionDefaults.tickLiving(event.getEntity());
    }
}
