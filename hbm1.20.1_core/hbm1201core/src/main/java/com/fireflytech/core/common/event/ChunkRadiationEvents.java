package com.fireflytech.core.common.event;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.common.radiation.RadiationSavedData;

/**
 * Old {@code ChunkRadiationHandlerSimple} persistence: the chunk field lives in the chunk NBT
 * ({@code hbm1201nuclear_radiation}) and the in-memory map only holds loaded chunks.
 *
 * <ul>
 *   <li>{@code ChunkDataEvent.Load} → restore the saved value (scheduled on the server thread;
 *       chunk deserialisation can run off-thread);</li>
 *   <li>{@code ChunkDataEvent.Save} → write the current value into the chunk NBT.</li>
 * </ul>
 *
 * <p>Unloading is handled by {@code RadiationSavedData.spreadTick}'s loaded predicate, not by
 * {@code ChunkEvent.Unload}: Forge posts that event <em>before</em> the chunk is saved, so
 * removing the entry there would make the save write 0. The next spread pass drops chunks that
 * are no longer loaded; their value lives in the chunk NBT until they load.</p>
 *
 * <p>{@code LevelEvent.Load/Unload} only maintain the per-dimension {@link RadiationSavedData}
 * instance cache: chunk saves can run on the IO thread and {@code DimensionDataStorage} is not
 * thread-safe.</p>
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChunkRadiationEvents {

    /** Old {@code ChunkRadiationHandlerSimple.NBT_KEY_CHUNK_RADIATION}. */
    public static final String KEY = "hbm1201nuclear_radiation";

    private ChunkRadiationEvents() {}

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            RadiationSavedData.get(level); // create it on the server thread, before chunk saves
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            RadiationSavedData.forget(level);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkDataEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        CompoundTag data = event.getData();
        if (!data.contains(KEY)) return;

        double value = data.getDouble(KEY);
        ChunkPos pos = event.getChunk().getPos();
        // Chunk deserialisation can be async; the field map is only touched on the server thread.
        level.getServer().execute(() -> {
            if (!level.isLoaded(new BlockPos(pos.getMinBlockX(), 0, pos.getMinBlockZ()))) return;
            RadiationSavedData.get(level).set(pos, value);
        });
    }

    @SubscribeEvent
    public static void onChunkSave(ChunkDataEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        event.getData().putDouble(KEY,
            RadiationSavedData.get(level).doseAtChunk(event.getChunk().getPos()));
    }
}
