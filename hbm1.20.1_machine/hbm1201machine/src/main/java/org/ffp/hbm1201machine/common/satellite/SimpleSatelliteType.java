package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteType;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Supplier;

/** Data-less satellite type (mapper/scanner/radar/relay) with legacy interface flags. */
public final class SimpleSatelliteType implements SatelliteType {

    private final ResourceLocation id;
    private final Supplier<Item> item;
    private final SatelliteInterface iface;
    private final Set<SatelliteAction> actions;

    public SimpleSatelliteType(String path, Supplier<Item> item, SatelliteInterface iface,
                               SatelliteAction... actions) {
        this.id = new ResourceLocation("hbm1201machine", path);
        this.item = item;
        this.iface = iface;
        this.actions = actions.length == 0
            ? Collections.emptySet()
            : Collections.unmodifiableSet(EnumSet.copyOf(java.util.List.of(actions)));
    }

    @Override
    public @NotNull ResourceLocation id() {
        return id;
    }

    @Override
    public @NotNull Satellite create() {
        return new SimpleSatellite(this);
    }

    @Override
    public Item item() {
        return item.get();
    }

    public SatelliteInterface interfaceType() {
        return iface;
    }

    public Set<SatelliteAction> actions() {
        return actions;
    }
}
