package org.ffp.hbm1201resource.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201resource.common.blockentity.BedrockOreBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Legacy 1073 {@code ore_bedrock} block, kept only as a save-migration shell: it is never
 * generated, has no item or creative entry and {@link BedrockOreBlockEntity} replaces it with
 * vanilla {@code minecraft:bedrock} on the first server tick after load.
 */
public class BedrockOreBlock extends Block implements EntityBlock {

    public BedrockOreBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BedrockOreBlockEntity(pos, state);
    }
}
