package org.ffp.hbmaddontemplate;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.radar.IRadarDetectable;
import com.fireflytech.core.api.radar.RadarTarget;

/**
 * Demo entity proving the core radar API: an addon entity only needs
 * {@link IRadarDetectable} to be picked up by first-party and addon radars.
 *
 * <p>It has no AI and no movement; {@code /summon hbmaddontemplate:demo_drone} is enough. The
 * entity is intentionally invisible on the client (no-op renderer) so it never disturbs the demo.
 */
public class DemoDroneEntity extends Entity implements IRadarDetectable {

    public DemoDroneEntity(EntityType<?> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public String radarName() {
        return "Demo Drone";
    }

    @Override
    public int blipLevel() {
        return RadarTarget.SPECIAL;
    }
}
