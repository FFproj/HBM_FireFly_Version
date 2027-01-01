package devmonitor;

import devmonitor.runtime.Profiler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * 资源 / 句柄泄漏检测（两项，独立可开关）。
 *
 *  F1 事件总线监听器数 —— tick/循环里重复 register、或 /reload 后不注销 → 监听器只增不减。
 *                        反射读 MinecraftForge.EVENT_BUS 内部 listeners 大小（字段名对不上则自动停用）。
 *  F2 打开文件描述符数 —— 只增不减 = 未关流/连接（仅 Unix 有该 MXBean；Windows 上本项 no-op）。
 *
 * 结论经 {@link Profiler#addFinding} 塞进统一报告。
 */
public class ResourceLeakDetector {
    private static final int INTERVAL_TICKS = Integer.getInteger("devmonitor.sampleIntervalTicks", 200);
    private static final int WINDOW = 12;

    private final boolean fdSupported = isUnixFdSupported();
    private int tickCounter = 0;
    private final Deque<Integer> listenerSamples = new ArrayDeque<>();
    private final Deque<Long> fdSamples = new ArrayDeque<>();
    private boolean listenerAlerted = false;
    private boolean fdAlerted = false;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (++tickCounter < INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        sample();
    }

    private void sample() {
        Integer listeners = eventBusListenerCount();
        if (listeners != null) {
            listenerSamples.addLast(listeners);
            while (listenerSamples.size() > WINDOW) {
                listenerSamples.removeFirst();
            }
            judgeListeners();
        }
        if (fdSupported) {
            Long fd = openFdCount();
            if (fd != null) {
                fdSamples.addLast(fd);
                while (fdSamples.size() > WINDOW) {
                    fdSamples.removeFirst();
                }
                judgeFd();
            }
        }
    }

    private void judgeListeners() {
        if (listenerSamples.size() < WINDOW) {
            return;
        }
        int first = listenerSamples.peekFirst();
        int last = listenerSamples.peekLast();
        boolean grew = last > first && last > first * 1.2;
        if (grew) {
            if (!listenerAlerted) {
                listenerAlerted = true;
                Map<String, String> d = new HashMap<>();
                d.put("listeners", first + " -> " + last);
                Profiler.addFinding("listener", "warn",
                        "事件总线监听器数从 " + first + " 涨到 " + last + "（疑似 tick/循环里重复 register 或 /reload 未注销）", d);
            }
        } else {
            listenerAlerted = false;
        }
    }

    private void judgeFd() {
        if (fdSamples.size() < WINDOW) {
            return;
        }
        long first = fdSamples.peekFirst();
        long last = fdSamples.peekLast();
        if (last > first * 1.2) {
            if (!fdAlerted) {
                fdAlerted = true;
                Map<String, String> d = new HashMap<>();
                d.put("fd", first + " -> " + last);
                Profiler.addFinding("fd", "warn",
                        "打开文件描述符数从 " + first + " 涨到 " + last + "（疑似未关闭流/连接）", d);
            }
        } else {
            fdAlerted = false;
        }
    }

    /** 反射读 Forge 事件总线内部 listeners 大小；字段找不到/类型不符则返回 null（本项自动停用）。 */
    private static Integer eventBusListenerCount() {
        try {
            Object bus = MinecraftForge.EVENT_BUS;
            for (Class<?> c = bus.getClass(); c != null; c = c.getSuperclass()) {
                try {
                    Field f = c.getDeclaredField("listeners");
                    f.setAccessible(true);
                    Object v = f.get(bus);
                    if (v instanceof Map<?, ?>) {
                        return ((Map<?, ?>) v).size();
                    }
                    if (v instanceof Collection<?>) {
                        return ((Collection<?>) v).size();
                    }
                } catch (NoSuchFieldException ignore) {
                    // 尝试父类字段
                }
            }
        } catch (Throwable ignore) {
        }
        return null;
    }

    private static boolean isUnixFdSupported() {
        try {
            return ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.UnixOperatingSystemMXBean;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Long openFdCount() {
        try {
            OperatingSystemMXBean b = ManagementFactory.getOperatingSystemMXBean();
            if (b instanceof com.sun.management.UnixOperatingSystemMXBean) {
                return ((com.sun.management.UnixOperatingSystemMXBean) b).getOpenFileDescriptorCount();
            }
        } catch (Throwable ignore) {
        }
        return null;
    }
}
