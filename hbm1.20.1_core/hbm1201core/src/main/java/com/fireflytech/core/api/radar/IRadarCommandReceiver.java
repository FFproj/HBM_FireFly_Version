package com.fireflytech.core.api.radar;

import net.minecraft.world.entity.Entity;

/**
 * Old {@code hbm.tileentity.IRadarCommandReceiver}: a block entity that accepts target commands
 * from a radar. The radar sends the current target through a {@code radar_linker} placed in one of
 * its slots 0..7 (turret links in 1.0.27).
 */
public interface IRadarCommandReceiver {

    /** Command the receiver to engage {@code entity}. */
    boolean sendCommandEntity(Entity entity);

    /** Command the receiver to aim at / fire on a map column. */
    boolean sendCommandPosition(int x, int y, int z);
}
