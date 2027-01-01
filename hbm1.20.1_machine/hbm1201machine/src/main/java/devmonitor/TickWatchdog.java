package devmonitor;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * tick 卡顿溯源。
 *
 * 原理（同社区 Tick Watchdog）：ServerTickEvent 的 START/END 夹住一次完整 server tick。
 * 一个守护线程每 50ms 检查：若主线程仍卡在同一次 tick 内、且耗时超过阈值，
 * 就打印 Server thread 的完整栈，并用 ">>" 标记第一个模组栈帧 —— 那就是卡顿源头。
 * 对"某个 AI 死循环 / tick 里同步 I/O / 访问未加载区块把 tick 拖到几百秒"这类问题一抓一个准。
 */
public class TickWatchdog {
    // 可用 -Ddevmonitor.tickThresholdMs=200 调整阈值，默认 100ms（约等于掉到 10 TPS）
    private static final long THRESHOLD_MS = Long.getLong("devmonitor.tickThresholdMs", 100L);

    private final AtomicLong tickStartNanos = new AtomicLong();
    private final AtomicBoolean inTick = new AtomicBoolean(false);
    private final AtomicBoolean dumped = new AtomicBoolean(false);

    public TickWatchdog() {
        Thread t = new Thread(this::run, "devmonitor-tick-watchdog");
        t.setDaemon(true);
        t.start();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            tickStartNanos.set(System.nanoTime());
            inTick.set(true);
        } else {
            inTick.set(false);
            dumped.set(false);
        }
    }

    private void run() {
        while (true) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                return;
            }
            if (!inTick.get() || dumped.get()) {
                continue;
            }
            long elapsedMs = (System.nanoTime() - tickStartNanos.get()) / 1_000_000L;
            if (elapsedMs < THRESHOLD_MS) {
                continue;
            }
            dumped.set(true); // 每次卡死只报一次，END 后复位
            dumpStuckTick(elapsedMs);
        }
    }

    private void dumpStuckTick(long elapsedMs) {
        StringBuilder sb = new StringBuilder();
        sb.append("==========================================\n");
        sb.append("[devmonitor] 单个 server tick 已耗时 ").append(elapsedMs)
          .append("ms（阈值 ").append(THRESHOLD_MS).append("ms），主线程栈如下：\n");

        StackTraceElement[] serverStack = null;
        for (Map.Entry<Thread, StackTraceElement[]> entry : Thread.getAllStackTraces().entrySet()) {
            if (!"Server thread".equals(entry.getKey().getName())) {
                continue;
            }
            serverStack = entry.getValue();
            break;
        }

        if (serverStack != null) {
            String cause = classifyCause(serverStack);
            if (cause != null) {
                sb.append(">>> 疑似卡顿原因：").append(cause).append("\n");
            }
            for (StackTraceElement frame : serverStack) {
                String cls = frame.getClassName();
                // ">>" = 疑似元凶（模组自己的代码），"  " = 框架/原版
                String mark = ModAttribution.isFramework(cls) ? "    " : " >> ";
                sb.append(mark).append(cls).append('.')
                  .append(frame.getMethodName()).append('(')
                  .append(frame.getFileName()).append(':')
                  .append(frame.getLineNumber()).append(")\n");
            }
        }
        sb.append("==========================================");
        DevMonitor.LOGGER.warn(sb.toString());
    }


    private static String classifyCause(StackTraceElement[] stack) {
        boolean chunk = false, io = false, scan = false;
        for (StackTraceElement frame : stack) {
            String cls = frame.getClassName();
            String m = frame.getMethodName();
            if (cls.contains("ChunkMap") || cls.contains("ServerChunkCache")
                    || cls.contains("ChunkStatus") || cls.contains("ChunkHolder")) {
                chunk = true;
            }
            if (cls.startsWith("java.io.") || cls.startsWith("java.net.")
                    || cls.startsWith("java.sql.") || cls.startsWith("java.nio.file.")
                    || cls.startsWith("java.nio.channels.") || cls.contains("okhttp")
                    || cls.contains("org.apache.http")) {
                io = true;
            }
            if (m.equals("getEntitiesOfClass") || m.equals("getEntities")
                    || cls.contains("EntityLookup")) {
                scan = true;
            }
        }
        if (chunk) {
            return "同步区块加载（访问了未加载区块，getBlockState/getChunk 触发阻塞）";
        }
        if (io) {
            return "tick 主线程同步 I/O（文件/网络/DB 读写），应移到异步线程";
        }
        if (scan) {
            return "疑似全量实体扫描（getEntitiesOfClass/getAll），应先 AABB 裁剪";
        }
        return null;
    }
}
