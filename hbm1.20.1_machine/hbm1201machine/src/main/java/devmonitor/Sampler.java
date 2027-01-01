package devmonitor;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;

/**
 * 周期性采样：内存 / GC / 玩家 / 实体 / 已加载区块。
 *
 * 怎么看：
 *  - heap used 随游戏时间"只涨不落" -> 内存泄漏（生命周期不对称 / 静态集合只增不清）
 *  - GC 次数/耗时快速上升、且伴随 tick 卡顿 -> 每 tick 分配率过高（GC 抖动，根因三）
 *  - 实体数/已加载区块数异常增长 -> 实体或区块引用未释放
 */
public class Sampler {
    // 可用 -Ddevmonitor.sampleIntervalTicks=200 调整，默认 200 tick（10 秒）采样一次
    private static final int INTERVAL_TICKS = Integer.getInteger("devmonitor.sampleIntervalTicks", 200);

    private int tickCounter = 0;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (++tickCounter < INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        sample(event.getServer());
    }

    private void sample(MinecraftServer server) {
        Runtime rt = Runtime.getRuntime();
        long used = rt.totalMemory() - rt.freeMemory();
        long max = rt.maxMemory();

        long gcCount = 0, gcTime = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            gcCount += bean.getCollectionCount();
            gcTime += bean.getCollectionTime();
        }

        int players = server.getPlayerCount();
        int entities = 0;
        int loadedChunks = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity ignored : level.getEntities().getAll()) {
                entities++;
            }
            // 注意：getLoadedChunksCount() 若与你本地映射名不同，删掉这一行即可，不影响其余统计。
            loadedChunks += level.getChunkSource().getLoadedChunksCount();
        }

        DevMonitor.LOGGER.info(
            "[devmonitor] heap used={}MB max={}MB | GC次数={} 耗时={}ms | 玩家={} 实体={} 已加载区块={}",
            used >> 20, max >> 20, gcCount, gcTime, players, entities, loadedChunks);
    }
}
