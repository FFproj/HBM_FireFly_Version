package org.ffp.hbm1201machine.common.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * First custom sound events of the machine module (old HBM sounds.json entries
 * {@code block.broadcast1/2/3}, {@code block.reactorStart}, {@code item.upgradePlug}).
 */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Hbm1201machine.MODID);

    /** Old {@code block.broadcast1} — the broadcaster's 25-block loop variants. */
    public static final RegistryObject<SoundEvent> BROADCAST_1 = register("block.broadcast1");
    public static final RegistryObject<SoundEvent> BROADCAST_2 = register("block.broadcast2");
    public static final RegistryObject<SoundEvent> BROADCAST_3 = register("block.broadcast3");
    /** Old {@code block.reactorStart} — radiobox on/off click. */
    public static final RegistryObject<SoundEvent> REACTOR_START = register("block.reactor_start");
    /** Old {@code block.screm} — the 32 screaming-scientist variants (Screm upgrade). */
    public static final RegistryObject<SoundEvent> SCREM = register("block.screm");
    /** Old {@code item.upgradePlug} — battery_spark inserted into the radiobox. */
    public static final RegistryObject<SoundEvent> UPGRADE_PLUG = register("item.upgrade_plug");
    /** Old {@code item.techBleep} — linker save/apply confirmation. */
    public static final RegistryObject<SoundEvent> TECH_BLEEP = register("item.tech_bleep");
    /** Old {@code item.techBoop} — linker failure (no destination stored). */
    public static final RegistryObject<SoundEvent> TECH_BOOP = register("item.tech_boop");
    /** Old {@code block.rbmk_explosion} — RBMK meltdown blast. */
    public static final RegistryObject<SoundEvent> RBMK_EXPLOSION =
        register("block.rbmk_explosion");
    /** Old {@code block.rbmk_az5_cover} — AZ-5 cover/servo. */
    public static final RegistryObject<SoundEvent> RBMK_AZ5_COVER =
        register("block.rbmk_az5_cover");
    /** Old {@code block.shutdown} — console SCRAM/AZ-5 shutdown horn. */
    public static final RegistryObject<SoundEvent> SHUTDOWN = register("block.shutdown");
    /** Old {@code block.steamEngineOperate} — RBMK boiler venting. */
    public static final RegistryObject<SoundEvent> STEAM_ENGINE =
        register("block.steam_engine_operate");
    /** Old {@code NTMSounds.LEVER_START} — RBMK lever pulled. */
    public static final RegistryObject<SoundEvent> LEVER_START = register("block.lever_start");
    /** Old {@code NTMSounds.LEVER_STOP} — RBMK lever reached its end position. */
    public static final RegistryObject<SoundEvent> LEVER_STOP = register("block.lever_stop");
    /** Old {@code NTMSounds.SPARK} — arc flash when a lever switches. */
    public static final RegistryObject<SoundEvent> SPARK = register("block.spark");
    /** Old {@code door.wgh_start} — RBMK autoloader piston lowering. */
    public static final RegistryObject<SoundEvent> WGH_START = register("door.wgh_start");
    /** Old {@code door.wgh_stop} — RBMK autoloader piston stopping. */
    public static final RegistryObject<SoundEvent> WGH_STOP = register("door.wgh_stop");
    /** Old {@code door.garage_move} — large-pad erector arm moving. */
    public static final RegistryObject<SoundEvent> GARAGE_MOVE = register("door.garage_move");
    /** Old {@code door.garage_stop} — large-pad erector arm stopping. */
    public static final RegistryObject<SoundEvent> GARAGE_STOP = register("door.garage_stop");
    /** Old {@code block.fusionReactorRunning} — fusion torus spin loop. */
    public static final RegistryObject<SoundEvent> FUSION_LOOP =
        register("block.fusion_reactor_running");
    /** Old {@code weapon.sparkShoot1/2/3} — forcefield impact. */
    public static final RegistryObject<SoundEvent> WEAPON_SPARK_SHOOT =
        register("weapon.spark_shoot");
    /** Old soyuz sounds. */
    public static final RegistryObject<SoundEvent> SOYUZ_READY = register("block.soyuz_ready");
    public static final RegistryObject<SoundEvent> SOYUZ_TAKEOFF = register("entity.soyuz_takeoff");
    public static final RegistryObject<SoundEvent> HATCH = register("alarm.hatch");
    public static final RegistryObject<SoundEvent> SOYUZED = register("alarm.soyuzed");
    /** Old {@code item.geiger1..6} — radiation HUD click. */
    public static final RegistryObject<SoundEvent> GEIGER = register("item.geiger");
    /** Old {@code weapon.nuclearExplosion} — the mushroom cloud's shockwave boom. */
    public static final RegistryObject<SoundEvent> NUCLEAR_EXPLOSION =
        register("weapon.nuclear_explosion");
    /** Old {@code weapon.missileTakeOff} — every launch pad at the moment of firing. */
    public static final RegistryObject<SoundEvent> MISSILE_TAKEOFF =
        register("weapon.missile_takeoff");

    // --- turret family ----------------------------------------------------------------------
    /** Old {@code turret.chekhov_fire} — Chekhov .50 cal shot. */
    public static final RegistryObject<SoundEvent> TURRET_CHEKHOV_FIRE =
        register("turret.chekhov_fire");
    /** Old {@code turret.sentry_fire} — Sentry 9mm burst. */
    public static final RegistryObject<SoundEvent> TURRET_SENTRY_FIRE =
        register("turret.sentry_fire");
    /** Old {@code turret.sentry_lockon} — Sentry acquired a new target. */
    public static final RegistryObject<SoundEvent> TURRET_SENTRY_LOCKON =
        register("turret.sentry_lockon");
    /** Old {@code turret.richard_fire} — Richard rocket launch. */
    public static final RegistryObject<SoundEvent> TURRET_RICHARD_FIRE =
        register("turret.richard_fire");
    /** Old {@code turret.jeremy_fire1..5} — Jeremy 240mm report. */
    public static final RegistryObject<SoundEvent> TURRET_JEREMY_FIRE =
        register("turret.jeremy_fire");
    /** Old {@code turret.jeremy_reload} — Jeremy breech reload. */
    public static final RegistryObject<SoundEvent> TURRET_JEREMY_RELOAD =
        register("turret.jeremy_reload");
    /** Old {@code turret.howard_fire} — Howard CIWS burst. */
    public static final RegistryObject<SoundEvent> TURRET_HOWARD_FIRE =
        register("turret.howard_fire");
    /** Old {@code turret.howard_reload} — Howard 100-round belt reload. */
    public static final RegistryObject<SoundEvent> TURRET_HOWARD_RELOAD =
        register("turret.howard_reload");
    /** Old {@code weapon.tauShoot} — Tauon uranium accelerator discharge. */
    public static final RegistryObject<SoundEvent> TURRET_TAUON_FIRE =
        register("turret.tauon_fire");
    /** Old {@code turret.mortarWhistle} — incoming artillery shell whistle. */
    public static final RegistryObject<SoundEvent> TURRET_MORTAR_WHISTLE =
        register("turret.mortar_whistle");
    /** Old {@code weapon.casing.small} — small brass casing bouncing on the ground. */
    public static final RegistryObject<SoundEvent> WEAPON_CASING_SMALL =
        register("weapon.casing_small");
    /** Old {@code weapon.mukeExplosion} — small nuclear blast (W9 shell, mini-nuke pod). */
    public static final RegistryObject<SoundEvent> WEAPON_MUKE_EXPLOSION =
        register("weapon.muke_explosion");

    // --- batch B2b-2: jetpack / dash loops ---------------------------------------------------
    /** Old {@code weapon.flamethrowerShoot} — regular/vector/steam-jetpack thrust noise. */
    public static final RegistryObject<SoundEvent> WEAPON_FLAMETHROWER_SHOOT =
        register("weapon.flamethrower_shoot");
    /** Old {@code weapon.immolatorShoot} — BJ and DNS jetpack thrust noise. */
    public static final RegistryObject<SoundEvent> WEAPON_IMMOLATOR_SHOOT =
        register("weapon.immolator_shoot");
    /** Old {@code weapon.rocketFlame} — the bismuth dash burst. */
    public static final RegistryObject<SoundEvent> WEAPON_ROCKET_FLAME =
        register("weapon.rocket_flame");
    /** 1094: old {@code weapon.tesla} — tesla coil and back-mounted tesla hit sound (4 variants). */
    public static final RegistryObject<SoundEvent> WEAPON_TESLA = register("weapon.tesla");

    // --- B2e: powered-suit footsteps -------------------------------------------------------
    /** Old {@code step.metal} — T51/AJR/BJ/FAU/DNS footstep. */
    public static final RegistryObject<SoundEvent> STEP_METAL = register("step.metal");
    /** Old {@code step.iron_jump}. */
    public static final RegistryObject<SoundEvent> STEP_IRON_JUMP = register("step.iron_jump");
    /** Old {@code step.iron_land}. */
    public static final RegistryObject<SoundEvent> STEP_IRON_LAND = register("step.iron_land");
    /** Old {@code step.powered} — RPA/NCRPA footsteps. */
    public static final RegistryObject<SoundEvent> STEP_POWERED = register("step.powered");

    private static RegistryObject<SoundEvent> register(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
            new ResourceLocation(Hbm1201machine.MODID, path)));
    }

    private ModSounds() {}

    public static void register(net.minecraftforge.eventbus.api.IEventBus bus) {
        SOUNDS.register(bus);
    }
}
