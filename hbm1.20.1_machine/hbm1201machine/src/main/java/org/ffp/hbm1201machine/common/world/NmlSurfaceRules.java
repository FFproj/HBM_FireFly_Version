package org.ffp.hbm1201machine.common.world;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Surface rules for the No Man's Land biome: dead soil on the floor, impact dirt below and
 * scattered trinitite patches. TerraBlender applies these rules to every biome in the
 * {@code hbm1201nuclear} namespace, so no explicit biome check is needed here.
 */
public final class NmlSurfaceRules {

    private static final SurfaceRules.RuleSource WASTE_EARTH = state(ModBlocks.WASTE_EARTH.get());
    private static final SurfaceRules.RuleSource IMPACT_DIRT = state(ModBlocks.IMPACT_DIRT.get());
    private static final SurfaceRules.RuleSource TRINITITE = state(ModBlocks.WASTE_TRINITITE.get());

    private NmlSurfaceRules() {
    }

    public static SurfaceRules.RuleSource makeRules() {
        return SurfaceRules.sequence(
            SurfaceRules.ifTrue(
                SurfaceRules.ON_FLOOR,
                SurfaceRules.sequence(
                    SurfaceRules.ifTrue(
                        SurfaceRules.noiseCondition(Noises.SWAMP, -0.03D, 0.03D),
                        TRINITITE),
                    WASTE_EARTH)),
            SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, IMPACT_DIRT));
    }

    private static SurfaceRules.RuleSource state(Block block) {
        BlockState blockState = block.defaultBlockState();
        return SurfaceRules.state(blockState);
    }
}
