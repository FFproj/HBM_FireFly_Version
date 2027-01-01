package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.Hbm1201machine;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-tick queue for deferred multiblock work.
 *
 * <p>{@code onLoad} runs inside the chunk-load callback; calling {@code place()} there can wait on
 * the chunk's own future (server watchdog) and place hundreds of blocks in one tick. This queue
 * resolves the master BE on the server tick, advances one machine by {@link #CELL_BUDGET} cells
 * per tick, and drains small cleanup tasks (e.g. obsolete part removal) with a separate budget.
 */
public final class MachinePlacementQueue {

    private record Pending(ResourceKey<Level> dimension, BlockPos master) {}

    /**
     * Cells placed per tick. A 533-cell machine costs ~50 ms if placed in one tick; 32 cells
     * keeps the slice work to a few milliseconds and finishes in about a second.
     */
    private static final int CELL_BUDGET = 32;
    private static final int TASK_BUDGET = 8;

    private static final Set<Pending> MACHINES = ConcurrentHashMap.newKeySet();
    private static final Deque<Runnable> TASKS = new ArrayDeque<>();
    /** Machine currently being placed; it stays here across ticks until its budget pass ends. */
    private static Pending active;

    private static long machinesQueued;
    private static long machinesRun;
    private static long tasksQueued;
    private static long tasksRun;
    private static long failures;
    private static long partsPlaced;
    private static long partsPresent;
    private static long placementNanos;
    private static long maxPlacementNanos;

    private MachinePlacementQueue() {}

    public static void enqueueMachine(ServerLevel level, BlockPos master) {
        if (MACHINES.add(new Pending(level.dimension(), master.immutable()))) {
            machinesQueued++;
        }
    }

    /** Rare one-shot cleanup; runs on the server tick, outside the chunk callback. */
    public static void enqueueTask(Runnable task) {
        TASKS.addLast(task);
        tasksQueued++;
    }

    public static void drain(MinecraftServer server) {
        int tasks = TASK_BUDGET;
        while (tasks-- > 0) {
            Runnable task = TASKS.pollFirst();
            if (task == null) break;
            try {
                task.run();
                tasksRun++;
            } catch (Throwable throwable) {
                failures++;
                Hbm1201machine.LOGGER.error("Deferred machine task failed", throwable);
            }
        }

        if (active == null) {
            Iterator<Pending> iterator = MACHINES.iterator();
            if (iterator.hasNext()) {
                active = iterator.next();
                iterator.remove();
            }
        }
        if (active != null) {
            ServerLevel level = server.getLevel(active.dimension());
            if (level == null) {
                active = null;
            } else if (!(level.getBlockEntity(active.master) instanceof MachineBlockEntity machine)
                || machine.isRemoved()) {
                active = null;
            } else {
                try {
                    long start = System.nanoTime();
                    MachineBlockEntity.PlacementStep step =
                        machine.runDeferredPlacementStep(CELL_BUDGET);
                    long elapsed = System.nanoTime() - start;
                    placementNanos += elapsed;
                    if (elapsed > maxPlacementNanos) maxPlacementNanos = elapsed;
                    partsPlaced += step.placed();
                    partsPresent += step.present();
                    if (step.done()) {
                        machinesRun++;
                        active = null;
                    }
                } catch (Throwable throwable) {
                    failures++;
                    active = null;
                    Hbm1201machine.LOGGER.error("Deferred placement failed", throwable);
                }
            }
        }
    }

    public static void clear() {
        MACHINES.clear();
        TASKS.clear();
        active = null;
    }

    public static int machineQueueDepth() { return MACHINES.size() + (active == null ? 0 : 1); }
    public static int taskQueueDepth() { return TASKS.size(); }
    public static long machinesQueuedCount() { return machinesQueued; }
    public static long machinesRunCount() { return machinesRun; }
    public static long tasksQueuedCount() { return tasksQueued; }
    public static long tasksRunCount() { return tasksRun; }
    public static long failedCount() { return failures; }
    public static long partsPlacedCount() { return partsPlaced; }
    public static long partsPresentCount() { return partsPresent; }
    public static long totalPlacementNanos() { return placementNanos; }
    public static long maxPlacementNanos() { return maxPlacementNanos; }

    /** R0/R1 baseline hook; per-batch timing is what R2's placement gate will consume. */
    public static void resetCounters() {
        machinesQueued = 0;
        machinesRun = 0;
        tasksQueued = 0;
        tasksRun = 0;
        failures = 0;
        partsPlaced = 0;
        partsPresent = 0;
        placementNanos = 0;
        maxPlacementNanos = 0;
    }
}
