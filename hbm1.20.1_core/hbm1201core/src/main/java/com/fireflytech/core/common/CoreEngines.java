package com.fireflytech.core.common;

import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.radiation.RadiationSystem;
import com.fireflytech.core.common.explosion.CoreBlastShapes;
import com.fireflytech.core.common.explosion.DefaultExplosionEngine;
import com.fireflytech.core.common.pollution.PollutionDefaults;
import com.fireflytech.core.common.radiation.DefaultRadiationEngine;

/**
 * Installs the core's working engine defaults.
 *
 * <p>A core-only installation then has functioning radiation and pollution systems; content
 * modules add data, effects and visuals on top. Existing installs are left alone so a content
 * module that replaces an engine is never overwritten by load order.</p>
 */
public final class CoreEngines {

    private CoreEngines() {}

    public static void installDefaults() {
        // Built-in terrain shapes must exist before the scheduler can resolve a spec.
        CoreBlastShapes.register();
        if (!ExplosionEngine.isInstalled()) {
            DefaultExplosionEngine.install();
        }
        if (!RadiationSystem.isInstalled()) {
            DefaultRadiationEngine.install();
        }
        if (!PollutionSystem.isInstalled()) {
            PollutionDefaults.install();
        }
    }
}
