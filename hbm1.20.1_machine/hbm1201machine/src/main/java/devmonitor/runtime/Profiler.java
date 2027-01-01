package devmonitor.runtime;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.ToLongFunction;

/**
 * 插桩探针的运行时记录器（无 Forge 依赖，纯 JDK）。
 *
 * 被插桩的 mod 方法在入口调 {@link #enter(String)}、每个出口（含异常）调 {@link #exit()}，
 * 异常路径还会在重抛前调 {@link #noteThrowable(Throwable)} 记录一次异常，事件处理器入口调
 * {@link #markHandler(String)} 标记。本类用「线程本地调用栈」把子方法耗时从父方法里扣除，得到两种口径：
 *   - 包含式 total：方法自身 + 它调用的所有东西
 *   - 独占式 self ：方法自身，不含子调用 —— 定位「方法自己慢 / 自己分配多」的主依据
 *
 * 报告（devmonitor-profile.json）除 4 张方法表外，还输出：
 *   - byException     ：哪些方法抛了什么异常（被上层吞掉的「静默失败」）
 *   - threadConfusion ：被多个线程调用的方法（错误线程访问/竞态候选）
 *   - eventHandlers   ：@SubscribeEvent 处理器是否被调用过（注册了但从不触发）
 *   - findings        ：Forge 侧检测器（内存泄漏/监听器/fd）经 {@link #addFinding} 塞入的结论
 *
 * 所有公开方法都吞掉异常：探针代码被插进 mod 的每个方法里，绝不能因统计本身抛异常而破坏 mod 逻辑。
 */
public final class Profiler {
    private Profiler() {}

    private static final com.sun.management.ThreadMXBean ALLOC_BEAN = allocBean();
    private static final Map<String, MethodStat> STATS = new ConcurrentHashMap<>();
    private static final Map<String, ExceptionStat> EXCEPTIONS = new ConcurrentHashMap<>();
    private static final Set<String> HANDLERS = ConcurrentHashMap.newKeySet();
    private static final List<Finding> FINDINGS = new CopyOnWriteArrayList<>();
    private static final String REPORT_PATH = System.getProperty("devmonitor.reportPath", "devmonitor-profile.json");
    private static final int TOP_N = Integer.getInteger("devmonitor.reportTopN", 100);

    /**
     * Per-call probe kill switch. The build instruments every mod method with
     * {@code enter()}/{@code exit()}; each call costs a {@code System.nanoTime()}, a
     * {@code getThreadAllocatedBytes()} VM call, a {@link Frame} allocation and several
     * contended atomics — several microseconds. For gameplay / performance testing in a dev run
     * start the JVM with {@code -Ddevmonitor.runtime.enabled=false}: the flag is {@code static
     * final}, so the JIT constant-folds every probe into a no-op and the dev run behaves like a
     * production build. The monitor mod itself (sampler, watchdog, leak detectors) keeps working.
     */
    private static final boolean ENABLED =
            Boolean.parseBoolean(System.getProperty("devmonitor.runtime.enabled", "true"));

    /** 线程本地调用栈：enter 压帧、exit 弹帧。 */
    private static final ThreadLocal<ArrayDeque<Frame>> STACK =
            ThreadLocal.withInitial(() -> new ArrayDeque<Frame>());
    /** 当前正在展开的异常（按实例去重，保证一次异常只记录到最深来源方法）。 */
    private static final ThreadLocal<Throwable> LAST_THROWN = new ThreadLocal<>();

    /** 一次调用：进入时刻 + 分配量 + 线程名，以及本方法内子调用累计的耗时/分配量。 */
    private static final class Frame {
        final String method;
        final long t0;
        final long a0;
        final String threadName;
        long childNanos;
        long childBytes;

        Frame(String method, long t0, long a0, String threadName) {
            this.method = method;
            this.t0 = t0;
            this.a0 = a0;
            this.threadName = threadName;
        }
    }

    private static com.sun.management.ThreadMXBean allocBean() {
        try {
            java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
            return bean instanceof com.sun.management.ThreadMXBean
                    ? (com.sun.management.ThreadMXBean) bean : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 当前线程累计分配字节数（不支持时返回 0）。 */
    private static long getAllocatedBytes() {
        try {
            if (ALLOC_BEAN == null) {
                return 0L;
            }
            long v = ALLOC_BEAN.getThreadAllocatedBytes(Thread.currentThread().getId());
            return v < 0 ? 0L : v;
        } catch (Throwable t) {
            return 0L;
        }
    }

    /** 方法入口：压入当前调用帧（同时记录线程名，供线程混淆检测）。 */
    public static void enter(String method) {
        if (!ENABLED) {
            return;
        }
        try {
            STACK.get().push(new Frame(method, System.nanoTime(), getAllocatedBytes(),
                    Thread.currentThread().getName()));
        } catch (Throwable ignored) {
            // 统计本身绝不能影响 mod 运行
        }
    }

    /** 方法出口：弹帧，记录包含式 + 独占式，并把本方法整体耗时计入父帧的 child。 */
    public static void exit() {
        if (!ENABLED) {
            return;
        }
        try {
            ArrayDeque<Frame> stack = STACK.get();
            if (stack.isEmpty()) {
                return;
            }
            Frame f = stack.pop();
            long elapsed = Math.max(0L, System.nanoTime() - f.t0);
            long alloc = Math.max(0L, getAllocatedBytes() - f.a0);
            long selfNanos = Math.max(0L, elapsed - f.childNanos);
            long selfBytes = Math.max(0L, alloc - f.childBytes);

            MethodStat ms = STATS.computeIfAbsent(f.method, k -> new MethodStat());
            ms.record(elapsed, alloc, selfNanos, selfBytes);
            ms.threads.computeIfAbsent(f.threadName, k -> new AtomicLong()).incrementAndGet();

            Frame parent = stack.peek();
            if (parent != null) {
                parent.childNanos += elapsed;
                parent.childBytes += alloc;
            } else {
                // 本线程调用栈完全退出：异常展开结束，释放去重标记
                LAST_THROWN.remove();
            }
        } catch (Throwable ignored) {
            // 统计本身绝不能影响 mod 运行
        }
    }

    /** 异常穿过被插桩方法时记录一次（按异常实例去重，天然定位到最深来源方法）。 */
    public static void noteThrowable(Throwable t) {
        if (!ENABLED) {
            return;
        }
        try {
            if (LAST_THROWN.get() == t) {
                return; // 已由更深的方法记录过
            }
            LAST_THROWN.set(t);
            String method = null;
            Frame f = STACK.get().peek();
            if (f != null) {
                method = f.method;
            }
            String exc = t.getClass().getName();
            String key = (method == null ? "<unknown>" : method) + '\u0000' + exc;
            EXCEPTIONS.computeIfAbsent(key, k -> new ExceptionStat())
                    .record(t.getMessage(), topFrame(t));
        } catch (Throwable ignored) {
            // 统计本身绝不能影响 mod 运行
        }
    }

    /** 标记该方法为 @SubscribeEvent 事件处理器（用于「注册了但从不触发」审计）。 */
    public static void markHandler(String method) {
        if (!ENABLED) {
            return;
        }
        try {
            HANDLERS.add(method);
        } catch (Throwable ignored) {
        }
    }

    /** Forge 侧检测器（内存泄漏 / 监听器 / fd）把结构化结论塞进报告。 */
    public static void addFinding(String category, String severity, String message, Map<String, String> detail) {
        try {
            FINDINGS.add(new Finding(category, severity, message, detail));
        } catch (Throwable ignored) {
        }
    }

    private static String topFrame(Throwable t) {
        try {
            StackTraceElement[] st = t.getStackTrace();
            if (st != null && st.length > 0) {
                StackTraceElement f = st[0];
                return f.getClassName() + "." + f.getMethodName()
                        + "(" + f.getFileName() + ":" + f.getLineNumber() + ")";
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(Profiler::writeReport, "devmonitor-profiler-dump"));
        int intervalSec = Integer.getInteger("devmonitor.reportIntervalSec", 60);
        Thread periodic = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(intervalSec * 1000L);
                } catch (InterruptedException e) {
                    return;
                }
                writeReport();
            }
        }, "devmonitor-profiler-periodic");
        periodic.setDaemon(true);
        periodic.start();
    }

    private static final class MethodStat {
        final AtomicLong calls = new AtomicLong();
        final AtomicLong totalNanos = new AtomicLong();   // 包含式耗时
        final AtomicLong maxNanos = new AtomicLong();     // 包含式单次最大
        final AtomicLong selfNanos = new AtomicLong();    // 独占式耗时（自身）
        final AtomicLong maxSelfNanos = new AtomicLong(); // 独占式单次最大
        final AtomicLong totalBytes = new AtomicLong();   // 包含式分配
        final AtomicLong selfBytes = new AtomicLong();    // 独占式分配
        final ConcurrentHashMap<String, AtomicLong> threads = new ConcurrentHashMap<>(); // 线程名 -> 调用次数

        void record(long totalNanos, long totalBytes, long selfNanos, long selfBytes) {
            calls.incrementAndGet();
            this.totalNanos.addAndGet(totalNanos);
            this.totalBytes.addAndGet(totalBytes);
            this.selfNanos.addAndGet(selfNanos);
            this.selfBytes.addAndGet(selfBytes);
            this.maxNanos.accumulateAndGet(totalNanos, Math::max);
            this.maxSelfNanos.accumulateAndGet(selfNanos, Math::max);
        }
    }

    private static final class ExceptionStat {
        final AtomicLong count = new AtomicLong();
        volatile String message;
        volatile String topFrame;

        void record(String msg, String top) {
            count.incrementAndGet();
            if (message == null) {
                message = (msg == null ? "" : msg);
            }
            if (topFrame == null) {
                topFrame = (top == null ? "" : top);
            }
        }
    }

    private static final class Finding {
        final String category;
        final String severity;
        final String message;
        final Map<String, String> detail;

        Finding(String category, String severity, String message, Map<String, String> detail) {
            this.category = category;
            this.severity = severity;
            this.message = message;
            this.detail = detail;
        }
    }

    private static synchronized void writeReport() {
        try {
            List<Map.Entry<String, MethodStat>> all = new ArrayList<>(STATS.entrySet());
            if (all.isEmpty() && EXCEPTIONS.isEmpty() && HANDLERS.isEmpty() && FINDINGS.isEmpty()) {
                return;
            }

            long calls = 0, selfNs = 0, totalNs = 0, selfBytes = 0, totalBytes = 0;
            for (Map.Entry<String, MethodStat> e : all) {
                MethodStat s = e.getValue();
                calls += s.calls.get();
                selfNs += s.selfNanos.get();
                totalNs += s.totalNanos.get();
                selfBytes += s.selfBytes.get();
                totalBytes += s.totalBytes.get();
            }

            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  \"_doc\": \"self*=方法自身独占(不含子调用),total*/maxMs/allocMB=包含式(含子调用)。定位卡顿/分配看 bySelfTime/bySelfAlloc；定位静默失败看 byException/eventHandlers；定位竞态看 threadConfusion；定位泄漏看 findings。\",\n");
            sb.append("  \"summary\": {\"methods\":").append(all.size())
              .append(",\"calls\":").append(calls)
              .append(",\"selfMs\":").append(fmt(selfNs / 1e6))
              .append(",\"totalMs\":").append(fmt(totalNs / 1e6))
              .append(",\"selfAllocMB\":").append(fmt(selfBytes / 1048576.0))
              .append(",\"allocMB\":").append(fmt(totalBytes / 1048576.0)).append("},\n");

            appendList(sb, "bySelfTime", sorted(all, s -> s.selfNanos.get()));
            sb.append(",\n");
            appendList(sb, "bySelfAlloc", sorted(all, s -> s.selfBytes.get()));
            sb.append(",\n");
            appendList(sb, "byTime", sorted(all, s -> s.totalNanos.get()));
            sb.append(",\n");
            appendList(sb, "byAlloc", sorted(all, s -> s.totalBytes.get()));
            sb.append(",\n");
            appendExceptions(sb);
            sb.append(",\n");
            appendThreadConfusion(sb);
            sb.append(",\n");
            appendHandlers(sb);
            sb.append(",\n");
            appendFindings(sb);
            sb.append("\n}\n");

            Path p = Path.of(REPORT_PATH);
            Files.write(p, sb.toString().getBytes(StandardCharsets.UTF_8));
            System.out.println("[devmonitor] 剖析报告已写入: " + p.toAbsolutePath());
        } catch (Throwable ignored) {
            // 写报告失败不影响游戏
        }
    }

    private static List<Map.Entry<String, MethodStat>> sorted(
            List<Map.Entry<String, MethodStat>> in, ToLongFunction<MethodStat> key) {
        List<Map.Entry<String, MethodStat>> out = new ArrayList<>(in);
        out.sort((a, b) -> Long.compare(key.applyAsLong(b.getValue()), key.applyAsLong(a.getValue())));
        return out;
    }

    private static void appendList(StringBuilder sb, String name, List<Map.Entry<String, MethodStat>> list) {
        sb.append("  \"").append(name).append("\": [");
        int n = Math.min(list.size(), TOP_N);
        for (int i = 0; i < n; i++) {
            Map.Entry<String, MethodStat> e = list.get(i);
            MethodStat s = e.getValue();
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\"method\":\"").append(json(e.getKey())).append("\"")
              .append(",\"calls\":").append(s.calls.get())
              .append(",\"selfMs\":").append(fmt(s.selfNanos.get() / 1e6))
              .append(",\"selfMaxMs\":").append(fmt(s.maxSelfNanos.get() / 1e6))
              .append(",\"selfAllocMB\":").append(fmt(s.selfBytes.get() / 1048576.0))
              .append(",\"totalMs\":").append(fmt(s.totalNanos.get() / 1e6))
              .append(",\"maxMs\":").append(fmt(s.maxNanos.get() / 1e6))
              .append(",\"allocMB\":").append(fmt(s.totalBytes.get() / 1048576.0))
              .append("}");
        }
        sb.append("\n  ]");
    }

    private static void appendExceptions(StringBuilder sb) {
        sb.append("  \"byException\": [");
        List<Map.Entry<String, ExceptionStat>> list = new ArrayList<>(EXCEPTIONS.entrySet());
        list.sort((a, b) -> Long.compare(b.getValue().count.get(), a.getValue().count.get()));
        int n = Math.min(list.size(), TOP_N);
        for (int i = 0; i < n; i++) {
            Map.Entry<String, ExceptionStat> e = list.get(i);
            String key = e.getKey();
            int sep = key.indexOf('\u0000');
            String method = sep < 0 ? key : key.substring(0, sep);
            String exc = sep < 0 ? "" : key.substring(sep + 1);
            ExceptionStat s = e.getValue();
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\"method\":\"").append(json(method)).append("\"")
              .append(",\"exception\":\"").append(json(exc)).append("\"")
              .append(",\"count\":").append(s.count.get())
              .append(",\"message\":\"").append(json(s.message == null ? "" : s.message)).append("\"")
              .append(",\"topFrame\":\"").append(json(s.topFrame == null ? "" : s.topFrame)).append("\"}");
        }
        sb.append("\n  ]");
    }

    private static void appendThreadConfusion(StringBuilder sb) {
        sb.append("  \"threadConfusion\": [");
        List<Map.Entry<String, MethodStat>> list = new ArrayList<>(STATS.entrySet());
        list.sort((a, b) -> Integer.compare(b.getValue().threads.size(), a.getValue().threads.size()));
        int written = 0;
        for (Map.Entry<String, MethodStat> e : list) {
            MethodStat s = e.getValue();
            if (s.threads.size() <= 1) {
                continue;
            }
            if (written > 0) {
                sb.append(",");
            }
            sb.append("\n    {\"method\":\"").append(json(e.getKey())).append("\"")
              .append(",\"distinctThreads\":").append(s.threads.size())
              .append(",\"threads\":[");
            boolean hasMc = false;
            for (String name : s.threads.keySet()) {
                if (isMcThread(name)) {
                    hasMc = true;
                    break;
                }
            }
            List<Map.Entry<String, AtomicLong>> tl = new ArrayList<>(s.threads.entrySet());
            tl.sort((x, y) -> Long.compare(y.getValue().get(), x.getValue().get()));
            int t = 0;
            for (Map.Entry<String, AtomicLong> te : tl) {
                if (t > 0) {
                    sb.append(",");
                }
                boolean suspicious = !isMcThread(te.getKey()) && hasMc;
                sb.append("{\"name\":\"").append(json(te.getKey())).append("\"")
                  .append(",\"calls\":").append(te.getValue().get())
                  .append(",\"suspicious\":").append(suspicious).append("}");
                t++;
            }
            sb.append("]}");
            written++;
            if (written >= TOP_N) {
                break;
            }
        }
        sb.append("\n  ]");
    }

    private static void appendHandlers(StringBuilder sb) {
        sb.append("  \"eventHandlers\": [");
        Map<String, Long> handlerExc = new HashMap<>();
        for (Map.Entry<String, ExceptionStat> e : EXCEPTIONS.entrySet()) {
            String key = e.getKey();
            int sep = key.indexOf('\u0000');
            String method = sep < 0 ? key : key.substring(0, sep);
            handlerExc.merge(method, e.getValue().count.get(), Long::sum);
        }
        List<String> handlers = new ArrayList<>(HANDLERS);
        Collections.sort(handlers);
        for (int i = 0; i < handlers.size(); i++) {
            String method = handlers.get(i);
            MethodStat s = STATS.get(method);
            long calls = s == null ? 0 : s.calls.get();
            long exc = handlerExc.getOrDefault(method, 0L);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\"method\":\"").append(json(method)).append("\"")
              .append(",\"calls\":").append(calls)
              .append(",\"exceptions\":").append(exc)
              .append(",\"neverFired\":").append(calls == 0).append("}");
        }
        sb.append("\n  ]");
    }

    private static void appendFindings(StringBuilder sb) {
        sb.append("  \"findings\": [");
        for (int i = 0; i < FINDINGS.size(); i++) {
            Finding f = FINDINGS.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\"category\":\"").append(json(f.category)).append("\"")
              .append(",\"severity\":\"").append(json(f.severity)).append("\"")
              .append(",\"message\":\"").append(json(f.message)).append("\"")
              .append(",\"detail\":{");
            if (f.detail != null && !f.detail.isEmpty()) {
                int d = 0;
                for (Map.Entry<String, String> de : f.detail.entrySet()) {
                    if (d > 0) {
                        sb.append(",");
                    }
                    sb.append("\"").append(json(de.getKey())).append("\":\"")
                      .append(json(de.getValue())).append("\"");
                    d++;
                }
            }
            sb.append("}}");
        }
        sb.append("\n  ]");
    }

    private static boolean isMcThread(String name) {
        return name.equals("Server thread") || name.equals("Render thread")
                || name.equals("main") || name.equals("Reference Handler")
                || name.equals("Finalizer") || name.equals("Signal Dispatcher")
                || name.equals("Notification Thread") || name.equals("Common-Cleaner")
                || name.equals("Attach Listener") || name.startsWith("Server console handler")
                || name.startsWith("Netty ");
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String json(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
