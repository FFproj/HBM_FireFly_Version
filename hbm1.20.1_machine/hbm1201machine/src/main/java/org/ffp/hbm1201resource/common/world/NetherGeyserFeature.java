package org.ffp.hbm1201resource.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.ffp.hbm1201resource.common.init.ModBlocks;

/** Old nether geyser: a single netherrack block with air above becomes geysir_nether. */
public final class NetherGeyserFeature extends Feature<NoneFeatureConfiguration> {

    public NetherGeyserFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        BlockPos pos = origin.below();
        if (!level.getBlockState(pos).is(Blocks.NETHERRACK)) return false;
        if (!level.getBlockState(origin).isAir()) return false;
        level.setBlock(pos, ModBlocks.GEYSIR_NETHER.get().defaultBlockState(), 2);
        return true;
    }
}
