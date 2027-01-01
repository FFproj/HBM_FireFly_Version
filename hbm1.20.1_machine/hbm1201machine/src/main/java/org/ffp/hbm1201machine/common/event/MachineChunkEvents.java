package org.ffp.hbm1201machine.common.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.block.SlicedMachinePartBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MachinePlacementQueue;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.ffp.hbm1201machine.common.init.SliceMultiblock;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Placement recovery for sliced machines.
 *
 * <p>Two triggers feed the same retry logic:
 * <ul>
 *   <li><b>Chunk load</b>: a machine whose footprint crosses a chunk border can have cells skipped
 *       while that chunk was unloaded. Footprints are at most 10 blocks from the master (chunk
 *       radius 1), so the 3x3 chunks around the loaded one are scanned.</li>
 *   <li><b>Incomplete set</b>: whenever a placement pass reports blocked cells, the master is
 *       remembered and retried once per second. This covers the player clearing an obstruction,
 *       explosions, and command edits — no chunk reload required.</li>
 * </ul>
 *
 * <p>Chunk-load work is queued and drained from {@link TickEvent.ServerTickEvent}. Running
 * {@code getBlockState} inside the chunk-load callback blocks on that chunk's own future (server
 * watchdog, observed 2026-10-25). A per-tick budget keeps a large forceload/world load bounded.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MachineChunkEvents {

    private record PendingChunk(ResourceKey<Level> dimension, ChunkPos pos) {}
    private record IncompleteKey(ResourceKey<Level> dimension, BlockPos master) {}

    private static final class Incomplete {
        final IncompleteKey key;
        int attempts;
        long nextRetry;

        Incomplete(IncompleteKey key) {
            this.key = key;
        }
    }

    private static final Set<PendingChunk> PENDING_CHUNKS = ConcurrentHashMap.newKeySet();
    private static final Map<IncompleteKey, Incomplete> INCOMPLETE = new ConcurrentHashMap<>();
    private static final int CHUNK_BUDGET = 8;
    private static final int INCOMPLETE_BUDGET = 8;
    private static final int MAX_PENDING_CHUNKS = 256;
    private static final int RETRY_INTERVAL = 20; // ticks
    private static final int MAX_RETRY_INTERVAL = 600; // 30 s, exponential backoff cap
    private static int tickCounter;

    private MachineChunkEvents() {}

    /** Remember a master whose shell is not complete; retried with exponential backoff. */
    public static void track(ServerLevel level, BlockPos master) {
        INCOMPLETE.computeIfAbsent(new IncompleteKey(level.dimension(), master.immutable()),
            Incomplete::new);
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        // The master's own onLoad is queued on MachinePlacementQueue. This 3x3 scan only helps a
        // known-incomplete machine complete when a neighbour chunk arrives; skip it otherwise.
        if (INCOMPLETE.isEmpty() || PENDING_CHUNKS.size() >= MAX_PENDING_CHUNKS) return;
        PENDING_CHUNKS.add(new PendingChunk(level.dimension(), event.getChunk().getPos()));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (!PENDING_CHUNKS.isEmpty()) {
            Iterator<PendingChunk> it = PENDING_CHUNKS.iterator();
            int budget = CHUNK_BUDGET;
            while (it.hasNext() && budget-- > 0) {
                PendingChunk pending = it.next();
                it.remove();
                ServerLevel level = server.getLevel(pending.dimension());
                if (level != null) retryAround(level, pending.pos());
            }
        }
        if (++tickCounter % RETRY_INTERVAL == 0 && !INCOMPLETE.isEmpty()) {
            retryIncomplete(server);
        }
        MachinePlacementQueue.drain(server);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING_CHUNKS.clear();
        INCOMPLETE.clear();
        MachinePlacementQueue.clear();
    }

    private static void retryAround(ServerLevel level, ChunkPos center) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk == null) continue;
                // place() adds part BEs to this chunk; iterating the live map throws CME.
                List<BlockEntity> candidates = new ArrayList<>(chunk.getBlockEntities().values());
                for (BlockEntity be : candidates) {
                    if (!(be instanceof MachineBlockEntity machine)
                        || machine.isRemoved() || machine.isFormed()) {
                        continue;
                    }
                    retry(level, machine);
                }
            }
        }
    }

    private static void retryIncomplete(MinecraftServer server) {
        Iterator<Map.Entry<IncompleteKey, Incomplete>> it = INCOMPLETE.entrySet().iterator();
        int budget = INCOMPLETE_BUDGET;
        while (it.hasNext() && budget > 0) {
            Map.Entry<IncompleteKey, Incomplete> entry = it.next();
            Incomplete incomplete = entry.getValue();
            ServerLevel level = server.getLevel(incomplete.key.dimension());
            if (level == null) {
                it.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now < incomplete.nextRetry) continue;
            budget--;
            BlockPos master = incomplete.key.master();
            if (!level.isLoaded(master)) {
                incomplete.nextRetry = now + RETRY_INTERVAL;
                continue;
            }
            if (!(level.getBlockEntity(master) instanceof MachineBlockEntity machine)
                || machine.isRemoved() || machine.isFormed()) {
                it.remove();
                continue;
            }
            if (retry(level, machine)) {
                it.remove();
            } else {
                incomplete.attempts++;
                incomplete.nextRetry = now + retryInterval(incomplete.attempts);
            }
        }
    }

    private static long retryInterval(int attempts) {
        int shift = Math.min(attempts, 5);
        return Math.min(MAX_RETRY_INTERVAL, (long) RETRY_INTERVAL << shift);
    }

    /** @return true when the machine is now complete. */
    private static boolean retry(ServerLevel level, MachineBlockEntity machine) {
        String name = machine.def().name();
        if (!SliceManifests.CELLS.containsKey(name)) return true; // not a sliced machine
        List<BlockPos> cells = MachinePortViews.placementCells(name);
        BlockState state = machine.getBlockState();
        if (!(state.getBlock() instanceof MachineBlock) || !state.hasProperty(MachineBlock.FACING)) {
            return true;
        }
        SlicedMachinePartBlock part = ModBlocks.SLICED_PARTS.get(name).get();
        Direction facing = state.getValue(MachineBlock.FACING);
        SliceMultiblock.PlacementResult result =
            SliceMultiblock.place(level, machine.getBlockPos(), facing, cells, part);
        if (result.complete()) {
            machine.setFormed(true);
            return true;
        }
        track(level, machine.getBlockPos());
        return false;
    }
}
