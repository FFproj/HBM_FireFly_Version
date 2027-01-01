package com.fireflytech.core.api.foundry;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A connected group of foundry channels, ported from {@code FoundryNetwork} (uninos). The old
 * network is deliberately tiny: it owns the node links and nothing else — flow/equalisation is
 * done by the channel TE. {@code update()} in 1.0.27 is a no-op.
 *
 * <p>The type lock is derived from the nodes, exactly like the old
 * {@code TileEntityFoundryChannel.canAcceptPartialPour}: reject a material when any linked node
 * already holds a different one.
 */
public final class FoundryNetwork {

    private final Set<FoundryNode> links = new LinkedHashSet<>();

    /** Live node set (unmodifiable view). */
    public Set<FoundryNode> links() {
        return Collections.unmodifiableSet(links);
    }

    public int size() {
        return links.size();
    }

    public boolean isEmpty() {
        return links.isEmpty();
    }

    public void add(FoundryNode node) {
        if (links.add(node)) {
            node.setNetwork(this);
        }
    }

    public void remove(FoundryNode node) {
        if (links.remove(node) && node.network() == this) {
            node.setNetwork(null);
        }
    }

    /**
     * Old type lock: every node with a non-null material must match {@code material}.
     * A {@code null} material (nothing being poured) is always accepted.
     */
    public boolean accepts(@Nullable ResourceLocation material) {
        if (material == null) return true;
        for (FoundryNode node : links) {
            ResourceLocation held = node.material();
            if (held != null && !held.equals(material)) return false;
        }
        return true;
    }

    /**
     * The single material shared by every non-empty node, or {@code null} when the network is
     * empty or holds more than one material (which {@link #accepts} prevents in normal play).
     */
    @Nullable
    public ResourceLocation type() {
        ResourceLocation found = null;
        for (FoundryNode node : links) {
            ResourceLocation held = node.material();
            if (held == null) continue;
            if (found == null) {
                found = held;
            } else if (!found.equals(held)) {
                return null;
            }
        }
        return found;
    }

    /** Clears node materials whose channel reports empty; called by the channel side. */
    public void clearMaterial(FoundryNode node) {
        node.setMaterial(null);
    }

    /** Moves every node of {@code other} into this network (used when two channel runs meet). */
    public void absorb(FoundryNetwork other) {
        if (other == this) return;
        for (FoundryNode node : new ArrayList<>(other.links)) {
            other.remove(node);
            add(node);
        }
    }

    /** Detaches all nodes (network teardown). */
    public void expire() {
        for (FoundryNode node : new ArrayList<>(links)) {
            remove(node);
        }
        links.clear();
    }

    @Override
    public String toString() {
        return "FoundryNetwork[" + links.size() + " nodes, type=" + type() + "]";
    }
}
