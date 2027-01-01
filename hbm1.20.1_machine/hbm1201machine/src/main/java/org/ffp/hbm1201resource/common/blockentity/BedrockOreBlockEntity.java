package org.ffp.hbm1201resource.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201resource.common.init.ModBlockEntities;
import org.ffp.hbm1201resource.common.init.ModBlocks;

/**
 * Save-migration shell for the removed 1073 bedrock ore deposit block. Old saves containing
 * {@code hbm1201resource:ore_bedrock} keep their block entity id long enough to load, then the
 * block is swapped to vanilla bedrock, which is now itself the mineable deposit.
 */
public class BedrockOreBlockEntity extends BlockEntity {

    private boolean conversionQueued;

    public BedrockOreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BEDROCK_ORE.get(), pos, state);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (conversionQueued || !(level instanceof ServerLevel server)) return;
        conversionQueued = true;
        server.getServer().execute(() -> {
            if (server.getBlockState(worldPosition).getBlock() == ModBlocks.BEDROCK_ORE.get()) {
                server.setBlockAndUpdate(worldPosition, Blocks.BEDROCK.defaultBlockState());
            }
        });
    }
}
