package devmonitor;

import devmonitor.runtime.Profiler;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 内存泄漏检测（三层，独立可开关）。
 *
 *  L1 GC 谷值趋势    —— 老年代 major GC 后的已用量只涨不落 = 泄漏硬证据（纯 JMX 守护线程）
 *  L2 弱引用世界探测 —— 世界/维度卸载后用 WeakReference 握住旧 world，dev-only System.gc() 后仍可达
 *                       即确认泄漏并 dump heap（服务端 LevelEvent.Unload + 客户端 level 身份变化）
 *  L3 实体/区块计数   —— 无世界扩张时实体数/已加载区块数持续爬升 = 泄漏提示（ServerTickEvent）
 *
 * 只「抓现行 + 定位」，不自动修复；结论经 {@link Profiler#addFinding} 塞进统一报告。
 */
public class MemoryLeakDetector {
    // ---- L1：老年代 GC 谷值趋势 ----
    private static final long L1_POLL_MS = 2000L;
    private static final int L1_WINDOW = Integer.getInteger("devmonitor.leak.majorGcWindow", 10);
    private static final double L1_RISE_PCT = Integer.getInteger("devmonitor.leak.troughRisePct", 25) / 100.0;

    private final GarbageCollectorMXBean majorGc;
    private final MemoryPoolMXBean oldGenPool;
    private long lastMajorGcCount = -1;
    private final Deque<Long> troughs = new ArrayDeque<>();
    private boolean l1Alerted = false;

    // ---- L2：弱引用世界探测 ----
    private static final long L2_GRACE_MS = Long.getLong("devmonitor.leak.graceTicks", 200L) * 50L;
    private static final boolean L2_ENABLED = Boolean.parseBoolean(System.getProperty("devmonitor.leak.probeWorldUnload", "true"));
    private static final boolean L2_HEAP_DUMP = Boolean.parseBoolean(System.getProperty("devmonitor.leak.heapDumpOnLeak", "true"));

    private static final class Probe {
        final WeakReference<Object> ref;
        long nextCheckAt;
        int aliveCount;

        Probe(Object o, long nextCheckAt) {
            this.ref = new WeakReference<>(o);
            this.nextCheckAt = nextCheckAt;
        }
    }

    private final Deque<Probe> probes = new ArrayDeque<>();

    // ---- L3：实体/区块计数趋势 ----
    private static final int L3_INTERVAL = 400; // tick（约 20s）
    private static final int L3_WINDOW = 12;
    private int l3TickCounter = 0;
    private final Deque<long[]> l3Samples = new ArrayDeque<>(); // {entities, loadedChunks}
    private boolean l3Alerted = false;

    public MemoryLeakDetector() {
        this.majorGc = findMajorGc();
        this.oldGenPool = findOldGenPool();
        Thread l1 = new Thread(this::l1Loop, "devmonitor-leak-gc-trough");
        l1.setDaemon(true);
        l1.start();
        Thread l2 = new Thread(this::l2Loop, "devmonitor-leak-world-probe");
        l2.setDaemon(true);
        l2.start();
    }

    // ================= L1 =================

    private static GarbageCollectorMXBean findMajorGc() {
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) {
            String n = b.getName().toLowerCase();
            if (n.contains("old") || n.contains("tenured") || n.contains("marksweep")) {
                return b;
            }
        }
        return null;
    }

    private static MemoryPoolMXBean findOldGenPool() {
        for (MemoryPoolMXBean p : ManagementFactory.getMemoryPoolMXBeans()) {
            String n = p.getName().toLowerCase();
            if (n.contains("old") || n.contains("tenured")) {
                return p;
            }
        }
        return null;
    }

    private void l1Loop() {
        while (true) {
            try {
                Thread.sleep(L1_POLL_MS);
            } catch (InterruptedException e) {
                return;
            }
            if (majorGc == null) {
                continue;
            }
            try {
                long c = majorGc.getCollectionCount();
                if (lastMajorGcCount < 0) {
                    lastMajorGcCount = c;
                    continue;
                }
                if (c == lastMajorGcCount) {
                    continue; // 两次轮询之间没有 major GC
                }
                lastMajorGcCount = c;
                long used = oldGenPool != null ? oldGenPool.getUsage().getUsed() : heapUsed();
                troughs.addLast(used);
                while (troughs.size() > 64) {
                    troughs.removeFirst();
                }
                judgeL1();
            } catch (Throwable ignored) {
            }
        }
    }

    private static long heapUsed() {
        return ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
    }

    private void judgeL1() {
        if (troughs.size() < L1_WINDOW) {
            return;
        }
        List<Long> window = new ArrayList<>(troughs).subList(troughs.size() - L1_WINDOW, troughs.size());
        long first = window.get(0);
        if (first <= 0) {
            return;
        }
        long min = window.stream().mapToLong(Long::longValue).min().orElse(first);
        if (min >= first * (1 + L1_RISE_PCT)) {
            if (!l1Alerted) {
                l1Alerted = true;
                Map<String, String> d = new HashMap<>();
                d.put("oldGenStartMB", String.valueOf(first >> 20));
                d.put("oldGenTroughMB", String.valueOf(min >> 20));
                d.put("majorGcWindow", String.valueOf(L1_WINDOW));
                Profiler.addFinding("leak", "warn",
                        "老年代 GC 谷值从 " + (first >> 20) + "MB 爬到 " + (min >> 20)
                                + "MB（" + L1_WINDOW + " 次 major GC 未回落），疑似内存泄漏", d);
            }
        } else {
            l1Alerted = false; // 谷值回落则复位，允许再次告警
        }
    }

    // ================= L2 =================

    private void addProbe(Object o) {
        if (!L2_ENABLED) {
            return;
        }
        synchronized (probes) {
            probes.add(new Probe(o, System.currentTimeMillis() + L2_GRACE_MS));
        }
    }

    private void l2Loop() {
        while (true) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return;
            }
            long now = System.currentTimeMillis();
            List<Probe> snapshot;
            synchronized (probes) {
                snapshot = new ArrayList<>(probes);
            }
            for (Probe p : snapshot) {
                if (now < p.nextCheckAt) {
                    continue;
                }
                try {
                    System.gc();
                } catch (Throwable ignored) {
                }
                if (p.ref.get() == null) {
                    synchronized (probes) {
                        probes.remove(p); // 已被回收，无泄漏
                    }
                } else {
                    p.aliveCount++;
                    if (p.aliveCount >= 2) {
                        synchronized (probes) {
                            probes.remove(p);
                        }
                        confirmLeak();
                    } else {
                        p.nextCheckAt = now + L2_GRACE_MS; // 再等一个宽限期复检
                    }
                }
            }
        }
    }

    private void confirmLeak() {
        String dump = L2_HEAP_DUMP ? dumpHeap() : null;
        Map<String, String> d = new HashMap<>();
        d.put("heapDump", dump == null ? "" : dump);
        Profiler.addFinding("leak", "warn",
                "世界/维度卸载后旧 world 仍可达（被强引用钉住），确认泄漏"
                        + (dump == null ? "" : "，heap dump: " + dump), d);
    }

    private static String dumpHeap() {
        try {
            com.sun.management.HotSpotDiagnosticMXBean bean =
                    ManagementFactory.getPlatformMXBean(com.sun.management.HotSpotDiagnosticMXBean.class);
            String name = "devmonitor-leak-" + System.currentTimeMillis() + ".hprof";
            bean.dumpHeap(name, true);
            return name;
        } catch (Throwable t) {
            return null;
        }
    }

    // ================= L2 / L3 事件钩子 =================

    /** 服务端：某 ServerLevel 卸载（切维度/关服）。 */
    @SubscribeEvent
    public void onLevelUnload(LevelEvent.Unload event) {
        addProbe(event.getLevel());
    }

    private Object lastClientLevel; // 客户端 level 引用身份（用于检测旧 ClientLevel 被替换）

    /**
     * 客户端：检测 Minecraft.getInstance().level 的引用身份变化（切维度/退出时旧 world 被换掉）。
     * ClientTickEvent 只会在客户端派发，故 Minecraft 引用在专用服务器上永远不会被解析。
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Object lvl = Minecraft.getInstance().level;
        if (lastClientLevel != null && lvl != lastClientLevel && lvl != null) {
            addProbe(lastClientLevel);
        }
        lastClientLevel = lvl;
    }

    /** 服务端 tick：L3 实体/区块计数趋势。 */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (++l3TickCounter < L3_INTERVAL) {
            return;
        }
        l3TickCounter = 0;
        long entities = 0, chunks = 0;
        MinecraftServer server = event.getServer();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity ignored : level.getEntities().getAll()) {
                entities++;
            }
            chunks += level.getChunkSource().getLoadedChunksCount();
        }
        l3Samples.addLast(new long[]{entities, chunks});
        while (l3Samples.size() > L3_WINDOW) {
            l3Samples.removeFirst();
        }
        judgeL3();
    }

    private void judgeL3() {
        if (l3Samples.size() < L3_WINDOW) {
            return;
        }
        long[] first = l3Samples.peekFirst();
        long[] last = l3Samples.peekLast();
        boolean grew = last[0] > first[0] * 1.2 && last[1] > first[1] * 1.2;
        if (grew) {
            if (!l3Alerted) {
                l3Alerted = true;
                Map<String, String> d = new HashMap<>();
                d.put("entities", first[0] + " -> " + last[0]);
                d.put("loadedChunks", first[1] + " -> " + last[1]);
                Profiler.addFinding("leak", "info",
                        "实体数/已加载区块数持续增长（无世界扩张时疑似泄漏）", d);
            }
        } else {
            l3Alerted = false;
        }
    }
}
