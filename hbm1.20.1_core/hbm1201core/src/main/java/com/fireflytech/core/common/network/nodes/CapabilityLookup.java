package com.fireflytech.core.common.network.nodes;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import org.jetbrains.annotations.Nullable;

/**
 * Capability lookup for network terminals.
 *
 * <p>Our own block entities expose an unsided capability, but foreign blocks often expose it only
 * on specific faces (or only on a null/default side). Try the preferred side (the face touching
 * the cable/pipe), then the unsided query, then all six faces. Never touches unloaded positions.
 */
@ApiStatus.Internal
public final class CapabilityLookup {

    private static final Direction[] SIDES = Direction.values();

    private CapabilityLookup() {
    }

    @Nullable
    public static <T> T find(Level level, BlockPos pos, Capability<T> capability,
                             @Nullable Direction preferredSide) {
        if (!level.isLoaded(pos)) return null;
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return null;

        if (preferredSide != null) {
            T value = be.getCapability(capability, preferredSide).orElse(null);
            if (value != null) return value;
        }
        T value = be.getCapability(capability, null).orElse(null);
        if (value != null) return value;

        for (Direction side : SIDES) {
            value = be.getCapability(capability, side).orElse(null);
            if (value != null) return value;
        }
        return null;
    }
}
