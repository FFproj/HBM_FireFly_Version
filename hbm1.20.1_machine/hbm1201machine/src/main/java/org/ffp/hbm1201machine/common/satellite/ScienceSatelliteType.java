package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/** Registered type of {@link ScienceSatellite}. */
public final class ScienceSatelliteType implements SatelliteType {

    private final ResourceLocation id;
    private final Supplier<Item> item;

    public ScienceSatelliteType(String path, Supplier<Item> item) {
        this.id = new ResourceLocation("hbm1201machine", path);
        this.item = item;
    }

    @Override
    public @NotNull ResourceLocation id() {
        return id;
    }

    @Override
    public @NotNull Satellite create() {
        return new ScienceSatellite(this);
    }

    @Override
    public Item item() {
        return item.get();
    }
}
