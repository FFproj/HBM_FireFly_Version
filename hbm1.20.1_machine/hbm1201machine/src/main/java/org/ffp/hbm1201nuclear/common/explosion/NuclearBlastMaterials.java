package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.explosion.BlastMaterials;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Nuclear content for the core column/ring crater: green balefire, sellafield slag and the
 * schrabidium → euphemium cluster conversion. Without this, a core-only game gets vanilla fire
 * and leaves clusters/slag untouched.
 */
public final class NuclearBlastMaterials implements BlastMaterials {

    public static final NuclearBlastMaterials INSTANCE = new NuclearBlastMaterials();

    private NuclearBlastMaterials() {}

    @Override
    public BlockState flame(boolean green) {
        if (green) return ModBlocks.BALEFIRE.get().defaultBlockState();
        return Blocks.FIRE.defaultBlockState();
    }

    @Override
    public BlockState sellafield() {
        return ModBlocks.SELLAFIELD_SLAKED.get().defaultBlockState();
    }

    @Override
    public @Nullable BlockState convertCluster(BlockState state) {
        if (state.is(ModBlocks.SCHRABIDIUM_CLUSTER.get())) {
            return ModBlocks.EUPHEMIUM_CLUSTER.get().defaultBlockState();
        }
        return null;
    }

    @Override
    public TagKey<Block> shockwaveFragileTag() {
        return BlockTags.create(new ResourceLocation("hbm1201nuclear", "shockwave_fragile"));
    }

    @Override
    public TagKey<Block> shockwaveResistantTag() {
        return BlockTags.create(new ResourceLocation("hbm1201nuclear", "shockwave_resistant"));
    }
}
