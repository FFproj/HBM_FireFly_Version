package com.fireflytech.core.api.network;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Identifies one node network inside a dimension.
 *
 * <p>Energy and item nets have neither a fluid nor a channel; fluid nets are split by
 * {@link Fluid}; connectivity nets (plasma/klystron/foundry/rebar, N4) are split by channel id.
 * Immutable and safe as a map key.
 */
public record NetworkKey(ResourceKey<Level> dimension, NodeKind kind,
                         @Nullable Fluid fluid, @Nullable ResourceLocation channel) {

    public NetworkKey {
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(kind, "kind");
        if (kind == NodeKind.FLUID && fluid == null) {
            throw new IllegalArgumentException("fluid network requires a fluid");
        }
        if (fluid != null && kind != NodeKind.FLUID) {
            throw new IllegalArgumentException("only fluid networks carry a fluid");
        }
        if (channel != null && kind != NodeKind.CONNECTIVITY) {
            throw new IllegalArgumentException("only connectivity networks carry a channel");
        }
    }

    public static NetworkKey energy(ResourceKey<Level> dimension) {
        return new NetworkKey(dimension, NodeKind.ENERGY, null, null);
    }

    public static NetworkKey fluid(ResourceKey<Level> dimension, Fluid fluid) {
        return new NetworkKey(dimension, NodeKind.FLUID, fluid, null);
    }

    /**
     * The single untyped fluid topology of a dimension (分析/536 P0). Unlike {@link #fluid}, this
     * key carries no fluid: pipes and terminals register once and settlement discovers the fluids
     * per component.
     */
    public static NetworkKey fluidTopology(ResourceKey<Level> dimension) {
        return new NetworkKey(dimension, NodeKind.FLUID_TOPOLOGY, null, null);
    }

    public static NetworkKey item(ResourceKey<Level> dimension) {
        return new NetworkKey(dimension, NodeKind.ITEM, null, null);
    }

    public static NetworkKey connectivity(ResourceKey<Level> dimension, ResourceLocation channel) {
        return new NetworkKey(dimension, NodeKind.CONNECTIVITY, null, Objects.requireNonNull(channel, "channel"));
    }

    /**
     * Reserved key for a future dedicated gas network. The dimension-wide graph is created on
     * demand; current gas content still registers as {@link NodeKind#FLUID}.
     */
    public static NetworkKey gas(ResourceKey<Level> dimension) {
        return new NetworkKey(dimension, NodeKind.GAS, null, null);
    }
}
