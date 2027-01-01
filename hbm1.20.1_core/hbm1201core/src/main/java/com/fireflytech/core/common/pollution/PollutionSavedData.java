package com.fireflytech.core.common.pollution;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import com.fireflytech.core.api.pollution.PollutionEffect;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.common.config.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Old {@code PollutionHandler.PollutionPerWorld}: a 64×64 block grid per dimension with four
 * pollution channels. The old file was a per-world {@code hbmpollution.dat}; the port uses a
 * level {@link SavedData} so it follows the dimension lifecycle and autosave.
 *
 * <p>The saved-data name stays {@code hbm1201nuclear_pollution} so existing worlds keep their
 * contamination after the move into core.</p>
 */
public final class PollutionSavedData extends SavedData {

    public static final String NAME = "hbm1201nuclear_pollution";

    /** Old grid resolution: {@code x >> 6}. */
    public static final int CELL_SHIFT = 6;
    private static final float MAX = 10_000.0F;
    static final float DESTRUCTION_THRESHOLD = 15.0F;
    /** Old ran 5 samples per cell every tick; condensed to one second, so 5 × 20. */
    private static final int DESTRUCTION_SAMPLES = 100;

    private final Map<Long, float[]> cells = new HashMap<>();

    public static PollutionSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            PollutionSavedData::load, PollutionSavedData::new, NAME);
    }

    /** Non-creating lookup for the per-second driver. */
    public static PollutionSavedData peek(ServerLevel level) {
        return level.getDataStorage().get(PollutionSavedData::load, NAME);
    }

    private static long key(int cellX, int cellZ) {
        return ((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL);
    }

    public float get(BlockPos pos, PollutionType type) {
        float[] cell = cells.get(key(pos.getX() >> CELL_SHIFT, pos.getZ() >> CELL_SHIFT));
        return cell == null ? 0.0F : cell[type.ordinal()];
    }

    public void increment(BlockPos pos, PollutionType type, float amount) {
        if (!Config.pollutionEnabled || amount == 0.0F) return;
        int cellX = pos.getX() >> CELL_SHIFT;
        int cellZ = pos.getZ() >> CELL_SHIFT;
        float[] cell = cells.computeIfAbsent(key(cellX, cellZ), ignored -> new float[PollutionType.VALUES.length]);
        float scaled = amount * (float) Config.pollutionMultiplier;
        cell[type.ordinal()] = clamp(cell[type.ordinal()] + scaled);
        setDirty();
    }

    public void set(BlockPos pos, PollutionType type, float amount) {
        int cellX = pos.getX() >> CELL_SHIFT;
        int cellZ = pos.getZ() >> CELL_SHIFT;
        float[] cell = cells.computeIfAbsent(key(cellX, cellZ), ignored -> new float[PollutionType.VALUES.length]);
        cell[type.ordinal()] = clamp(amount);
        setDirty();
    }

    public void clear() {
        cells.clear();
        setDirty();
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(MAX, value));
    }

    // --- old updateSystem (every 60 ticks) ------------------------------------

    /** Old SOOT/POISON diffusion and per-tick decay, condensed to one pass every 60 ticks. */
    public void spreadPass() {
        if (cells.isEmpty()) return;
        // Build the next grid from scratch: self (decayed) plus the neighbours' share.
        Map<Long, float[]> next = new HashMap<>();

        for (Map.Entry<Long, float[]> entry : cells.entrySet()) {
            long key = entry.getKey();
            int cellX = (int) (key >> 32);
            int cellZ = (int) key;
            float[] data = entry.getValue().clone();
            float[] neighbours = new float[PollutionType.VALUES.length];

            int soot = PollutionType.SOOT.ordinal();
            int poison = PollutionType.POISON.ordinal();
            int heavy = PollutionType.HEAVYMETAL.ordinal();

            if (data[soot] > 10.0F) {
                neighbours[soot] = data[soot] * 0.05F;
                data[soot] *= 0.8F;
            }
            data[soot] *= 0.99F;
            data[heavy] *= 0.9995F;

            if (data[poison] > 10.0F) {
                neighbours[poison] = data[poison] * 0.025F;
                data[poison] *= 0.9F;
            } else {
                data[poison] *= 0.995F;
            }

            put(next, key, data);
            for (int[] offset : NEIGHBOURS) {
                put(next, key(cellX + offset[0], cellZ + offset[1]), neighbours);
            }
        }

        cells.clear();
        cells.putAll(next);
        setDirty();
    }

    /** Calls {@link PollutionEffect#onSpread} for every cell; only used when effects are registered. */
    void notifySpread(ServerLevel level) {
        List<PollutionEffect> effects = PollutionSystem.effects();
        if (effects.isEmpty()) return;
        for (Map.Entry<Long, float[]> entry : cells.entrySet()) {
            int cellX = (int) (entry.getKey() >> 32);
            int cellZ = (int) (long) entry.getKey();
            for (PollutionEffect effect : effects) {
                effect.onSpread(level, cellX, cellZ, entry.getValue());
            }
        }
    }

    private static final int[][] NEIGHBOURS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static void put(Map<Long, float[]> map, long key, float[] add) {
        float[] existing = map.computeIfAbsent(key, ignored -> new float[PollutionType.VALUES.length]);
        boolean any = false;
        for (int i = 0; i < existing.length; i++) {
            existing[i] = clamp(existing[i] + add[i]);
            if (existing[i] > 0.0F) any = true;
        }
        if (!any) map.remove(key);
    }

    // --- old handleWorldDestruction (per tick, sampled here once per second) ---

    /** Poison above the threshold turns surface grass to coarse dirt and kills plants. */
    public void destructionPass(ServerLevel level) {
        if (cells.isEmpty()) return;

        List<Long> hot = new ArrayList<>();
        for (Map.Entry<Long, float[]> entry : cells.entrySet()) {
            if (entry.getValue()[PollutionType.POISON.ordinal()] > DESTRUCTION_THRESHOLD) {
                hot.add(entry.getKey());
            }
        }
        if (hot.isEmpty()) return;

        // Old sampled every polluted cell on every tick, not a random subset.
        for (long key : hot) {
            int cellX = (int) (key >> 32);
            int cellZ = (int) key;
            float poison = cells.getOrDefault(key, ZERO)[PollutionType.POISON.ordinal()];
            for (int i = 0; i < DESTRUCTION_SAMPLES; i++) {
                int x = (cellX << CELL_SHIFT) + level.random.nextInt(1 << CELL_SHIFT);
                int z = (cellZ << CELL_SHIFT) + level.random.nextInt(1 << CELL_SHIFT);
                if (!level.isLoaded(new BlockPos(x, 0, z))) continue;

                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)
                    - level.random.nextInt(3) + 1;
                BlockPos pos = new BlockPos(x, y, z);
                for (PollutionEffect effect : PollutionSystem.effects()) {
                    effect.onDestroy(level, pos, PollutionType.POISON, poison);
                }
                destroyAt(level, pos);
            }
        }
    }

    private static final float[] ZERO = new float[PollutionType.VALUES.length];

    /** One old destruction sample: grass/dirt becomes coarse dirt, plants and leaves vanish. */
    public static void destroyAt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)) {
            level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), 3);
        } else if (state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS)
            || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
            || state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS)
            || state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS)
            || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM)
            || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.VINE)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    // --- persistence ----------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, float[]> entry : cells.entrySet()) {
            CompoundTag cell = new CompoundTag();
            cell.putInt("cellX", (int) (entry.getKey() >> 32));
            cell.putInt("cellZ", (int) (long) entry.getKey());
            float[] values = entry.getValue();
            for (PollutionType type : PollutionType.VALUES) {
                cell.putFloat(type.name(), values[type.ordinal()]);
            }
            list.add(cell);
        }
        tag.put("cells", list);
        return tag;
    }

    public static PollutionSavedData load(CompoundTag tag) {
        PollutionSavedData data = new PollutionSavedData();
        ListTag list = tag.getList("cells", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag cell = list.getCompound(i);
            float[] values = new float[PollutionType.VALUES.length];
            boolean any = false;
            for (PollutionType type : PollutionType.VALUES) {
                values[type.ordinal()] = cell.getFloat(type.name());
                if (values[type.ordinal()] > 0.0F) any = true;
            }
            if (any) data.cells.put(key(cell.getInt("cellX"), cell.getInt("cellZ")), values);
        }
        return data;
    }

    public int size() {
        return cells.size();
    }
}
