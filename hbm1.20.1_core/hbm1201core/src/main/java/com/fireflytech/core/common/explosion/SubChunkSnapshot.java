package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable copy of one 16×16×16 section, the 1.20.1 counterpart of the old
 * {@code com.hbm.util.SubChunkSnapshot}.
 *
 * <p>Snapshots are built on the server thread (the only place chunks may be touched) and then
 * read by the ray-tracing workers. The palette keeps memory at ~8 KB per section instead of a
 * 4096-entry {@code BlockState[]}; {@link #EMPTY} is shared by every all-air section.</p>
 */
final class SubChunkSnapshot {

    static final SubChunkSnapshot EMPTY = new SubChunkSnapshot(
        new BlockState[] {Blocks.AIR.defaultBlockState()}, new float[] {0.0F}, null);

    private final BlockState[] palette;
    private final float[] resistance;
    private final short[] data;

    private SubChunkSnapshot(BlockState[] palette, float[] resistance, short[] data) {
        this.palette = palette;
        this.resistance = resistance;
        this.data = data;
    }

    /**
     * Copies one section. {@code sectionY} is the index inside the chunk (0 = the bottom section),
     * i.e. {@code (worldY - level.getMinBuildHeight()) >> 4}.
     */
    static SubChunkSnapshot capture(ServerLevel level, int chunkX, int chunkZ, int sectionY) {
        LevelChunk chunk = level.getChunk(chunkX, chunkZ);
        LevelChunkSection section = chunk.getSection(sectionY);
        if (section == null || section.hasOnlyAir()) return EMPTY;

        PalettedContainer<BlockState> states = section.getStates();
        BlockState air = Blocks.AIR.defaultBlockState();

        List<BlockState> palette = new ArrayList<>(16);
        List<Float> resistances = new ArrayList<>(16);
        palette.add(air);
        resistances.add(0.0F);
        Map<BlockState, Short> index = new HashMap<>(32);
        index.put(air, (short) 0);

        short[] data = new short[16 * 16 * 16];
        boolean allAir = true;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunkX << 4;
        int baseY = level.getMinBuildHeight() + (sectionY << 4);
        int baseZ = chunkZ << 4;

        for (int ly = 0; ly < 16; ly++) {
            int rowBase = ly << 8;
            for (int lz = 0; lz < 16; lz++) {
                int columnBase = rowBase | (lz << 4);
                for (int lx = 0; lx < 16; lx++) {
                    BlockState state = states.get(lx, ly, lz);
                    if (state == air || state.isAir()) {
                        continue; // index 0 is the implicit air slot
                    }
                    allAir = false;
                    Short slot = index.get(state);
                    if (slot == null) {
                        slot = (short) palette.size();
                        palette.add(state);
                        // The level-aware resistance is not thread-safe; capture it here, on the
                        // server thread, so the ray workers only read plain floats.
                        resistances.add(state.getExplosionResistance(level,
                            pos.set(baseX + lx, baseY + ly, baseZ + lz), null));
                        index.put(state, slot);
                    }
                    data[columnBase | lx] = slot;
                }
            }
        }

        if (allAir) return EMPTY;

        float[] resistanceTable = new float[resistances.size()];
        for (int i = 0; i < resistanceTable.length; i++) {
            resistanceTable[i] = resistances.get(i);
        }
        return new SubChunkSnapshot(palette.toArray(new BlockState[0]), resistanceTable, data);
    }

    /** Local coordinates within the section: {@code x/z} 0–15, {@code y} the world y & 15. */
    BlockState get(int x, int y, int z) {
        if (data == null) return Blocks.AIR.defaultBlockState();
        short slot = data[(y << 8) | (z << 4) | x];
        return slot >= 0 && slot < palette.length ? palette[slot] : Blocks.AIR.defaultBlockState();
    }

    /** Blast resistance captured on the server thread with the level-aware method. */
    float resistanceAt(int x, int y, int z) {
        if (data == null) return 0.0F;
        short slot = data[(y << 8) | (z << 4) | x];
        return slot >= 0 && slot < resistance.length ? resistance[slot] : 0.0F;
    }
}
