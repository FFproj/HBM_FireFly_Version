package org.ffp.hbm1201machine.common.satellite;

import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.api.satellite.SatelliteType;

import java.util.Set;

/** Satellite without instance data (mapper/scanner/radar/relay); flags come from its type. */
public final class SimpleSatellite extends Satellite {

    private final SimpleSatelliteType type;

    public SimpleSatellite(SimpleSatelliteType type) {
        this.type = type;
    }

    @Override
    public SatelliteType type() {
        return type;
    }

    @Override
    public SatelliteInterface interfaceType() {
        return type.interfaceType();
    }

    @Override
    public Set<SatelliteAction> actions() {
        return type.actions();
    }
}
