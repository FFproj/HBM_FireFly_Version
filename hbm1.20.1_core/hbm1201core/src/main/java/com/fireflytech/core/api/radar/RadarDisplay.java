package com.fireflytech.core.api.radar;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A radar display (radar screen) registered with {@link RadarService}. The first-party
 * {@code RadarScreenBehavior} implements this; addon screens can implement it the same way and
 * receive the same target list.
 *
 * <p>Registration is lifecycle-managed: implementers should register from
 * {@code MachineBehavior.onLoad} and unregister from {@code onUnload}.
 */
public interface RadarDisplay {

    void acceptRadarData(Level level, BlockPos radarPos, List<RadarTarget> targets, int range);
}
