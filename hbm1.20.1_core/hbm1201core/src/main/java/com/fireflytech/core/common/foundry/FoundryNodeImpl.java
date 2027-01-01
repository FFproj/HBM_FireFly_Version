package com.fireflytech.core.common.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.foundry.FoundryNetwork;
import com.fireflytech.core.api.foundry.FoundryNode;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Default {@link FoundryNode} used by {@link FoundryNetworkManager}. The old
 * {@code FoundryChannel.FoundryNode} added uninos bookkeeping on top of exactly these three
 * fields (position, network, type).
 */
public final class FoundryNodeImpl implements FoundryNode {

    private final BlockPos pos;
    @Nullable
    private FoundryNetwork network;
    @Nullable
    private ResourceLocation material;

    public FoundryNodeImpl(BlockPos pos) {
        this.pos = Objects.requireNonNull(pos, "pos");
    }

    @Override
    public BlockPos pos() {
        return pos;
    }

    @Override
    @Nullable
    public FoundryNetwork network() {
        return network;
    }

    @Override
    public void setNetwork(@Nullable FoundryNetwork network) {
        this.network = network;
    }

    @Override
    @Nullable
    public ResourceLocation material() {
        return material;
    }

    @Override
    public void setMaterial(@Nullable ResourceLocation material) {
        this.material = material;
    }

    /** Detaches from the network (old {@code UniNodespace.destroyNode}). */
    public void expire() {
        if (network != null) {
            FoundryNetwork old = network;
            network = null;
            old.remove(this);
        }
    }

    @Override
    public String toString() {
        return "FoundryNode" + pos + "[" + material + "]";
    }
}
