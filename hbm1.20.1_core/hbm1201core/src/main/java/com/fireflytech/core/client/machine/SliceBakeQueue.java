package com.fireflytech.core.client.machine;

import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.SectionPos;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Client-main-thread queue for lazy slice bakes.
 *
 * <p>The old path executed every queued cell in one frame and called
 * {@link LevelRenderer#setBlocksDirty} once per block position. This queue caps the number of
 * bakes per client tick and dirties sections through {@link LevelRenderer#setSectionDirty}, so a
 * large machine's first load cannot stall a single frame or rebuild the same section 27 times.
 */
public final class SliceBakeQueue {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DEFAULT_BUDGET = 32;
    /** Stop starting new bakes after this much time even if the task budget is not exhausted. */
    private static final long DEFAULT_TIME_BUDGET_NANOS = 4_000_000L;

    private static final Deque<Runnable> QUEUE = new ArrayDeque<>();
    private static int budget = DEFAULT_BUDGET;
    private static long timeBudgetNanos = DEFAULT_TIME_BUDGET_NANOS;

    private static long enqueued;
    private static long baked;
    private static long failed;
    private static long sectionsDirty;

    private SliceBakeQueue() {}

    public static void enqueue(Runnable task) {
        QUEUE.addLast(task);
        enqueued++;
    }

    /** Run bakes until the task or time budget is hit; called from the client tick. */
    public static void drain() {
        int remaining = budget;
        long deadline = System.nanoTime() + timeBudgetNanos;
        while (remaining-- > 0) {
            Runnable task = QUEUE.pollFirst();
            if (task == null) return;
            try {
                task.run();
                baked++;
            } catch (Throwable throwable) {
                failed++;
                LOGGER.error("Slice bake task failed", throwable);
            }
            // Check after the task: a single expensive slice may already exceed the budget, but
            // starting another one would make the frame worse. 32 tasks covers 254/493-cell
            // machines in roughly 0.5–2 s instead of 3–6 s with the old per-tick cap of 4.
            if (System.nanoTime() >= deadline) return;
        }
    }

    /** Mark one section dirty; the caller passes a packed {@link SectionPos} long. */
    public static void dirty(LevelRenderer renderer, long sectionKey) {
        if (renderer == null) return;
        renderer.setSectionDirty(SectionPos.x(sectionKey), SectionPos.y(sectionKey),
            SectionPos.z(sectionKey));
        sectionsDirty++;
    }

    /** Drops pending work after a resource reload; the old models are no longer referenced. */
    public static void clear() {
        QUEUE.clear();
    }

    public static int budget() {
        return budget;
    }

    public static void setBudget(int bakesPerTick) {
        budget = Math.max(1, bakesPerTick);
    }

    public static void setTimeBudgetMillis(double millis) {
        timeBudgetNanos = Math.max(1L, (long) (millis * 1_000_000L));
    }

    public static int queueDepth() {
        return QUEUE.size();
    }

    public static long enqueuedCount() { return enqueued; }
    public static long bakedCount() { return baked; }
    public static long failedCount() { return failed; }
    public static long dirtySectionCount() { return sectionsDirty; }

    /** R0/R1 performance-counter hook; devmonitor can sample these without touching the queue. */
    public static void resetCounters() {
        enqueued = 0;
        baked = 0;
        failed = 0;
        sectionsDirty = 0;
    }
}
