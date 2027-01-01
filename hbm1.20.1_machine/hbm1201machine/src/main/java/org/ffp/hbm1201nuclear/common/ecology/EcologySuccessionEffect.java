package org.ffp.hbm1201nuclear.common.ecology;

import com.fireflytech.core.api.pollution.PollutionEffect;
import com.fireflytech.core.api.pollution.PollutionType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Content-side pollution hook for the ecology succession. It updates the per-cell stage on
 * diffusion and performs a small, budgeted number of surface conversions. No core changes.
 */
public final class EcologySuccessionEffect implements PollutionEffect {

    public static final EcologySuccessionEffect INSTANCE = new EcologySuccessionEffect();

    /** Samples per cell on a diffusion pass (every 60 ticks per polluted cell). */
    private static final int SPREAD_SAMPLES = 4;

    private EcologySuccessionEffect() {}

    @Override
    public void onSpread(ServerLevel level, int cellX, int cellZ, float[] values) {
        EcologySavedData data = EcologySavedData.get(level);
        EcologyStage current = EcologyStage.byOrdinal(data.stage(cellX, cellZ));
        EcologyStage target = EcologyRules.targetStage(values, current);
        if (target != current) {
            data.setStage(cellX, cellZ, target.ordinal());
        }
        if (target == EcologyStage.HEALTHY) return;

        int baseX = cellX << EcologySavedData.CELL_SHIFT;
        int baseZ = cellZ << EcologySavedData.CELL_SHIFT;
        for (int i = 0; i < SPREAD_SAMPLES; i++) {
            int x = baseX + level.random.nextInt(1 << EcologySavedData.CELL_SHIFT);
            int z = baseZ + level.random.nextInt(1 << EcologySavedData.CELL_SHIFT);
            if (!level.isLoaded(new BlockPos(x, level.getMinBuildHeight(), z))) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            EcologyRules.convertColumn(level, new BlockPos(x, y, z), target);
        }
    }

    @Override
    public void onDestroy(ServerLevel level, BlockPos pos, PollutionType type, float value) {
        // The destruction pass samples 100 positions per hot cell every 20 ticks; only convert
        // a quarter of those to keep block updates bounded.
        if (level.random.nextInt(4) != 0) return;
        EcologyStage stage = EcologyStage.byOrdinal(
            EcologySavedData.get(level).stageAt(pos.getX(), pos.getZ()));
        EcologyRules.convertColumn(level, pos, stage);
    }
}
