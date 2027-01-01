package com.fireflytech.core.api.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A registered satellite kind (old {@code Satellite.registerSatellite(class, item)}), identified by a
 * stable {@link ResourceLocation}. Type ids are persisted in world data; register new types by
 * appending, never reuse or rename an existing id.
 *
 * <p>The optional {@link #item()} links the type to its satellite item so inventory/command code can
 * resolve a held stack to a type. It may be {@code null} for non-item satellites.
 */
public interface SatelliteType {

    @NotNull
    ResourceLocation id();

    /** Creates a fresh, unconfigured instance. Must not return {@code null}. */
    @NotNull
    Satellite create();

    /** Satellite item that launches this type, or {@code null}. */
    default @Nullable Item item() {
        return null;
    }
}
