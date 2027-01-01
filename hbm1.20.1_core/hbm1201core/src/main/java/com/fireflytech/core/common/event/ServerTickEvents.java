package com.fireflytech.core.common.event;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import com.fireflytech.core.common.explosion.NuclearBlastFreeze;
import com.fireflytech.core.common.explosion.NukeExplosionScheduler;
import com.fireflytech.core.common.network.nodes.EnergyNet;
import com.fireflytech.core.common.network.nodes.FluidNet;
import com.fireflytech.core.common.pollution.PollutionDefaults;
import com.fireflytech.core.common.radiation.RadiationDefaults;

/**
 * Centralized server drivers. Runs once per server tick at {@code Phase.END} — after block
 * entities and entities have ticked — so it sees each machine's freshly produced/consumed energy
 * and each entity's final position for the radiation pass.
 *
 * <ul>
 *   <li>{@link EnergyNet#settle} / {@link FluidNet#settle} — no-ops for dimensions with no nodes;</li>
 *   <li>{@link RadiationDefaults#tick} — one entity/field pass per second;</li>
 *   <li>{@link PollutionDefaults#tick} — one destruction/spread pass per second/per three seconds.</li>
 * </ul>
 *
 * <p>Every driver returns immediately when its config switch is off or its storage is empty, so
 * a core-only installation costs a few null checks per dimension per tick.</p>
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerTickEvents {

    private ServerTickEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        for (ServerLevel level : server.getAllLevels()) {
            EnergyNet.settle(level);
            FluidNet.settle(level);
            NukeExplosionScheduler.tick(level);
            // Keep the blast area's scheduled block/fluid ticks suppressed while a large crater
            // is being carved (water, sand, redstone).
            NuclearBlastFreeze.tick(level);
            RadiationDefaults.tick(level, tick);
            PollutionDefaults.tick(level, tick);
            RbmkReactors.tick(level);
        }
    }
}
