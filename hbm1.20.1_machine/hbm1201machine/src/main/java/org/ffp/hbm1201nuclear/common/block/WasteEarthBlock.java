package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code WasteEarth} (waste_earth / waste_mycelium):
 * <ul>
 *   <li>mycelium applies the radiation potion (level III, 30 s) to anything walking on it;</li>
 *   <li>mycelium spreads to dirt/grass/mycelium/waste_earth in a 3×3×3 volume whose target has
 *       open sky;</li>
 *   <li>both decay back to dirt in darkness (old light &lt; 4 check).</li>
 * </ul>
 * Drops dirt via the loot table, like the old {@code getItemDropped}.
 */
public class WasteEarthBlock extends Block {

    private final boolean mycelium;

    public WasteEarthBlock(BlockBehaviour.Properties properties, boolean mycelium) {
        super(properties.randomTicks());
        this.mycelium = mycelium;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (mycelium && !level.isClientSide && entity instanceof LivingEntity living) {
            // Old onEntityWalking applied the potion to every living entity; the effect itself
            // decides what becomes dose (immunity/creative/environment buffer).
            ModEffects.giveRadiation(living, 30 * 20, 3);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (mycelium) {
            spread(level, pos);
        }
        // Old cleanup: waste turns back into dirt under low light, or everywhere when the
        // cleanupDeadDirt config is on (old RadiationConfig.RADWORLD_03_regrow).
        if (NuclearConfig.cleanupDeadDirt || level.getMaxLocalRawBrightness(pos.above()) < 4) {
            level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        }
    }

    private static void spread(ServerLevel level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos target = pos.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(target);
                    boolean convertable = state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK)
                        || state.is(Blocks.MYCELIUM);
                    if (!convertable) continue;
                    BlockPos above = target.above();
                    if (!level.getBlockState(above).isSolidRender(level, above)) {
                        level.setBlockAndUpdate(target,
                            org.ffp.hbm1201nuclear.common.init.ModBlocks.WASTE_MYCELIUM.get()
                                .defaultBlockState());
                    }
                }
            }
        }
    }
}
