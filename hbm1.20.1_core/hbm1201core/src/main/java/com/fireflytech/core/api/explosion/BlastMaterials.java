package com.fireflytech.core.api.explosion;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Content-supplied blocks for the shared crater engines. The core carves terrain on its own; a
 * module that wants its own fire/slag/cluster blocks installs an implementation through
 * {@link ExplosionEngine#installMaterials}.
 *
 * <p>The default returns air for flame and {@code null} for the rest, so a core-only game still
 * gets working craters without any nuclear content.</p>
 */
public interface BlastMaterials {

    /** Flame placed at the bottom of a column; {@code green} selects the balefire variant. */
    BlockState flame(boolean green);

    /** Slag block placed under the crater floor (old sellafield_slaked); null = leave the stone. */
    @Nullable
    BlockState sellafield();

    /**
     * Converts an ore-cluster state hit by a column (old schrabidium → euphemium).
     *
     * @return the replacement state, or null when this block is not a cluster
     */
    @Nullable
    BlockState convertCluster(BlockState state);

    /** Blocks the shockwave ring may break (default: {@code fireflytechcore:shockwave_fragile}). */
    default TagKey<Block> shockwaveFragileTag() {
        return BlockTags.create(new ResourceLocation("fireflytechcore", "shockwave_fragile"));
    }

    /** Blocks the shockwave ring must spare (default: {@code fireflytechcore:shockwave_resistant}). */
    default TagKey<Block> shockwaveResistantTag() {
        return BlockTags.create(new ResourceLocation("fireflytechcore", "shockwave_resistant"));
    }
}
