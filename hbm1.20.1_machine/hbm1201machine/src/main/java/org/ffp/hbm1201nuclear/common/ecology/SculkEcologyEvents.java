package org.ffp.hbm1201nuclear.common.ecology;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Every 5 s: irradiated sculk spreads to nearby stone and slowly absorbs chunk radiation. */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SculkEcologyEvents {

    private static final double HOT_THRESHOLD = 10.0D;
    private static final int MAX_CHUNKS = 16;
    private static final int SPREAD_BUDGET = 8;

    private SculkEcologyEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.getGameTime() % 100L != 0L) continue;
            process(level);
        }
    }

    private static void process(ServerLevel level) {
        List<ChunkPos> hot = RadiationSystem.hotChunks(level, HOT_THRESHOLD);
        int start = hot.isEmpty() ? 0 : (int) ((level.getGameTime() / 100L) % hot.size());
        for (int n = 0; n < hot.size() && n < MAX_CHUNKS; n++) {
            ChunkPos chunk = hot.get((start + n) % hot.size());
            SculkEcology.spread(level, chunk, SPREAD_BUDGET, false);
            SculkEcology.absorb(level, chunk);
        }
    }
}
