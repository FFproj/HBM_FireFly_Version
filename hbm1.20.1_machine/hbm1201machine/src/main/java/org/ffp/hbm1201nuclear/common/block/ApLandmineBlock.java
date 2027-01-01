package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.ffp.hbm1201nuclear.common.bomb.LandmineSpec;

/**
 * Community edition anti-personnel mine: the same trigger/defuse logic as {@link LandmineBlock},
 * but with a camo variant chosen from the biome it is placed in.
 *
 * <p>The variant property needs its own subclass because {@code createBlockStateDefinition} runs
 * from the {@link Block} constructor, before {@code LandmineBlock.spec} is assigned.</p>
 */
public class ApLandmineBlock extends LandmineBlock {

    public enum ApVariant implements StringRepresentable {
        GRASS("grass"),
        SNOW("snow"),
        DESERT("desert"),
        STONE("stone");

        private final String name;

        ApVariant(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<ApVariant> AP_VARIANT =
        EnumProperty.create("variant", ApVariant.class);

    public ApLandmineBlock(LandmineSpec spec) {
        super(spec);
        registerDefaultState(defaultBlockState().setValue(AP_VARIANT, ApVariant.GRASS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AP_VARIANT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        if (!canSurvive(defaultBlockState(), context.getLevel(), pos)) return null;
        return defaultBlockState().setValue(AP_VARIANT,
            variantFor(context.getLevel(), pos));
    }

    /** Cold biomes use snow, hot/dry deserts use sand, high ground stone, otherwise grass. */
    public static ApVariant variantFor(Level level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        if (biome.coldEnoughToSnow(pos)) return ApVariant.SNOW;
        if (biome.getBaseTemperature() >= 0.95F
            && biome.getModifiedClimateSettings().downfall() <= 0.1F) {
            return ApVariant.DESERT;
        }
        if (pos.getY() >= 96) return ApVariant.STONE;
        return ApVariant.GRASS;
    }
}
