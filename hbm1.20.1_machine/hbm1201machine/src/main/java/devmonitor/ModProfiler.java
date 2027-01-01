package devmonitor;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 采样式「模组方法执行时间 + 内存概况」剖析器（无 mixin / 无 agent / 无外部依赖，纯 JDK 栈采样）。
 *
 * 原理与 JFR / async-profiler 的采样一致：一个守护线程每隔 {@code SAMPLE_INTERVAL_MS} 抓一次所有线程的栈，
 * 统计每个「模组方法」出现在栈顶（当前正在执行的最近模组帧）的次数 —— 次数占比 ≈ 该方法占用的时间。
 * 每 {@code REPORT_INTERVAL_MS} 把 Top-N 热方法连同 heap / GC 概况打到 DEBUG。
 *
 * 局限（务必理解）：采样给的是「近似时间」，不是逐方法精确计时；每方法的「内存」（分配量）采样拿不到精确值，
 * 需要用已启用的 JFR（settings=profile 含方法采样 + 大对象分配采样），事后用 jfr/jmc 分析。
 */
public class ModProfiler {
    private static final int SAMPLE_INTERVAL_MS = Integer.getInteger("devmonitor.profile.sampleIntervalMs", 100);
    private static final int REPORT_INTERVAL_MS = Integer.getInteger("devmonitor.profile.reportIntervalMs", 10_000);
    private static final int TOP_N = Integer.getInteger("devmonitor.profile.topN", 20);

    private final Map<String, Long> selfTime = new ConcurrentHashMap<>();
    private final AtomicBoolean running = new AtomicBoolean(true);

    public ModProfiler() {
        Thread sampler = new Thread(this::sampleLoop, "devmonitor-profiler");
        sampler.setDaemon(true);
        sampler.start();
        Thread reporter = new Thread(this::reportLoop, "devmonitor-profiler-report");
        reporter.setDaemon(true);
        reporter.start();
    }

    private void sampleLoop() {
        while (running.get()) {
            long start = System.nanoTime();
            for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
                // 栈顶最近的「模组帧」= 当前正在执行的模组方法（时间归属）
                StackTraceElement mod = ModAttribution.firstModFrame(e.getValue());
                if (mod != null) {
                    selfTime.merge(mod.getClassName() + "." + mod.getMethodName(), 1L, Long::sum);
                }
            }
            long costMs = (System.nanoTime() - start) / 1_000_000L;
            try {
                Thread.sleep(Math.max(1, SAMPLE_INTERVAL_MS - costMs));
            } catch (InterruptedException ie) {
                return;
            }
        }
    }

    private void reportLoop() {
        while (running.get()) {
            try {
                Thread.sleep(REPORT_INTERVAL_MS);
            } catch (InterruptedException ie) {
                return;
            }
            report();
        }
    }

    private void report() {
        Map<String, Long> snapshot = new HashMap<>(selfTime);
        selfTime.clear();

        long total = snapshot.values().stream().mapToLong(Long::longValue).sum();
        if (total == 0) {
            return; // 这段时间没有采到模组代码在执行
        }

        long gcCount = 0, gcTime = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            gcCount += bean.getCollectionCount();
            gcTime += bean.getCollectionTime();
        }
        Runtime rt = Runtime.getRuntime();
        long used = rt.totalMemory() - rt.freeMemory();

        StringBuilder sb = new StringBuilder();
        sb.append("==========================================\n");
        sb.append("[devmonitor] 模组方法采样 Top-").append(TOP_N)
          .append("（近 ").append(REPORT_INTERVAL_MS / 1000).append("s，采样 ").append(total)
          .append(" 次；heap used=").append(used >> 20).append("MB / max=").append(rt.maxMemory() >> 20)
          .append("MB；GC 次数=").append(gcCount).append(" 累计耗时=").append(gcTime).append("ms）\n");
        snapshot.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
            .limit(TOP_N)
            .forEach(e -> sb.append(String.format("  %5.1f%%  %6d  %s\n",
                100.0 * e.getValue() / total, e.getValue(), e.getKey())));
        sb.append("==========================================");
        DevMonitor.LOGGER.debug(sb.toString());
    }
}
