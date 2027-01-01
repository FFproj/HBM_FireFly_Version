package com.fireflytech.core.common.event;

import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.common.network.nodes.EnergyNet;
import com.fireflytech.core.common.network.nodes.FluidNet;
import com.fireflytech.core.common.network.nodes.ItemNet;

/**
 * Binds {@link EnergyNet} cleanup to world unload so the node registry never accumulates
 * entries for dimensions that no longer exist (CLAUDE.md §7 lifecycle symmetry).
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WorldUnloadEvents {

    private WorldUnloadEvents() {}

    @SubscribeEvent
    public static void onWorldUnload(LevelEvent.Unload event) {
        // Nodes live server-side only; skip the client world teardown.
        if (event.getLevel() instanceof Level level && !level.isClientSide()) {
            EnergyNet.clear(level.dimension());
            FluidNet.clear(level.dimension());
            ItemNet.clear(level.dimension());
        }
    }
}
