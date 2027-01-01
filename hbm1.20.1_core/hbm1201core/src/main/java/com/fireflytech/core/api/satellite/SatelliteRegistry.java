package com.fireflytech.core.api.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global satellite type registry (old {@code Satellite.satellites} + {@code itemToClass}).
 *
 * <p>Registration is expected during mod construction/common setup, before any world is loaded.
 * Duplicate ids or duplicate items are rejected and the first registration wins, mirroring the old
 * mod's {@code registerSatellite} guard. The registry is append-only: persisted satellites resolve
 * their type by id at load time.
 */
public final class SatelliteRegistry {

    private static final Map<ResourceLocation, SatelliteType> TYPES = new LinkedHashMap<>();
    private static final Map<Item, SatelliteType> BY_ITEM = new IdentityHashMap<>();

    private SatelliteRegistry() {
    }

    /**
     * Registers a type. Returns {@code false} when the id or its non-null item is already taken.
     */
    public static synchronized boolean register(@NotNull SatelliteType type) {
        ResourceLocation id = type.id();
        if (TYPES.containsKey(id)) {
            return false;
        }
        Item item = type.item();
        if (item != null && BY_ITEM.containsKey(item)) {
            return false;
        }
        TYPES.put(id, type);
        if (item != null) {
            BY_ITEM.put(item, type);
        }
        return true;
    }

    @Nullable
    public static synchronized SatelliteType get(@Nullable ResourceLocation id) {
        return id == null ? null : TYPES.get(id);
    }

    @Nullable
    public static synchronized SatelliteType byItem(@Nullable Item item) {
        return item == null ? null : BY_ITEM.get(item);
    }

    /** Creates a type by id, or returns {@code null} for an unknown id. */
    @Nullable
    public static Satellite create(@Nullable ResourceLocation id) {
        SatelliteType type = get(id);
        return type == null ? null : type.create();
    }

    /** Snapshot of all registered types in registration order. */
    public static synchronized Collection<SatelliteType> types() {
        return Collections.unmodifiableList(new java.util.ArrayList<>(TYPES.values()));
    }

    public static synchronized int size() {
        return TYPES.size();
    }
}
