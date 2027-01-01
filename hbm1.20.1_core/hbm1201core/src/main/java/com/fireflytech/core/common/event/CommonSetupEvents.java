package com.fireflytech.core.common.event;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.common.CoreEngines;
import com.fireflytech.core.common.init.ModMaterials;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.rbmk.RbmkManager;
import com.fireflytech.core.api.rbmk.RbmkReactors;

/**
 * Loading-time (MOD bus) setup. Kept out of the @Mod main class per code-structure
 * spec §3 / §8.
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CommonSetupEvents {

    private CommonSetupEvents() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        // Plain registry seeding is thread-safe on the setup thread.
        ModMaterials.registerDefaults();
        // Working defaults for the radiation and pollution engines, so a core-only install is
        // functional. A content module may install its own before or after; we never overwrite.
        CoreEngines.installDefaults();
        // RBMK reactor manager: discovery, ticking, snapshots and the developer API.
        if (!RbmkReactors.isInstalled()) RbmkReactors.install(new RbmkManager());
        // Network channel registration must run off the loading thread.
        event.enqueueWork(Network::register);
    }
}
