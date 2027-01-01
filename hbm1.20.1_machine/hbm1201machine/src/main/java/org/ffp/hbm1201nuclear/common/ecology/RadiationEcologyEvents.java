package org.ffp.hbm1201nuclear.common.ecology;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Radiation-driven crystal/calcite/sculk conversion. Runs once per 100 ticks (5 s) over hot
 * loaded chunks, scans only sections whose palette contains a target, and stops after a
 * small per-pass budget.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RadiationEcologyEvents {

    private static final double HOT_THRESHOLD = 10.0D;
    private static final int MAX_CHUNKS = 32;
    private static final int BUDGET = 64;

    private RadiationEcologyEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.getGameTime() % 100L != 0L) continue;
            process(level);
        }
    }

    private static void process(ServerLevel level) {
        List<net.minecraft.world.level.ChunkPos> hot =
            RadiationSystem.hotChunks(level, HOT_THRESHOLD);
        if (hot.isEmpty()) return;

        int start = (int) ((level.getGameTime() / 100L) % hot.size());
        int budget = BUDGET;
        for (int n = 0; n < hot.size() && n < MAX_CHUNKS && budget > 0; n++) {
            net.minecraft.world.level.ChunkPos chunkPos = hot.get((start + n) % hot.size());
            if (!level.isLoaded(new BlockPos(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ()))) {
                continue;
            }
            LevelChunk chunk = level.getChunk(chunkPos.x, chunkPos.z);
            double field = RadiationSystem.field(level, chunkPos);
            if (field < HOT_THRESHOLD) continue;

            int minY = level.getMinBuildHeight();
            for (int index = 0; index < chunk.getSectionsCount() && budget > 0; index++) {
                LevelChunkSection section = chunk.getSection(index);
                if (section.hasOnlyAir() || !section.maybeHas(EcologyRules::isRadiationTarget)) {
                    continue;
                }
                int baseY = minY + (index << 4);
                for (int y = 0; y < 16 && budget > 0; y++) {
                    for (int x = 0; x < 16 && budget > 0; x++) {
                        for (int z = 0; z < 16 && budget > 0; z++) {
                            BlockPos pos = new BlockPos(chunkPos.getMinBlockX() + x,
                                baseY + y, chunkPos.getMinBlockZ() + z);
                            if (EcologyRules.convertRadiation(level, pos, field)) {
                                budget--;
                            }
                        }
                    }
                }
            }
        }
    }
}
