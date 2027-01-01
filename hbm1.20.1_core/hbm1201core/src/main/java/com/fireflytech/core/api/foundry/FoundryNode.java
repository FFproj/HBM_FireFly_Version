package com.fireflytech.core.api.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * One foundry channel node (old {@code FoundryChannel.FoundryNode}): a channel position that
 * belongs to at most one {@link FoundryNetwork} and remembers the material currently in it.
 *
 * <p>The node type is the network type lock: a pour is rejected when any node on the network
 * already holds a different material (see {@link FoundryNetwork#accepts(ResourceLocation)}).
 */
public interface FoundryNode {

    BlockPos pos();

    @Nullable
    FoundryNetwork network();

    void setNetwork(@Nullable FoundryNetwork network);

    /** Material held by this node, or {@code null} while empty. */
    @Nullable
    ResourceLocation material();

    void setMaterial(@Nullable ResourceLocation material);
}
