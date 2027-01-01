package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModParticles;

/**
 * Reference-port contrail sampling for missiles: one batched {@code missile_contrail} puff per
 * block flown, capped at ten per tick, laid along the segment between the previous and current
 * client positions. The particles themselves carry ten quads each, so a fast missile keeps a
 * dense trail without one particle object per visual puff.
 *
 * <p>Only the client spawns; servers never see a particle call.
 */
public final class MissileContrails {

    private static final int MAX_PER_TICK = 10;
    /** Reference {@code HbmParticleHandlers.spawnContrail}: 350-block spawn cull. */
    private static final double MAX_DISTANCE = 350.0D;

    private MissileContrails() {}

    /** Prebuilt missiles: orange 60..80 tick puffs that drift backwards a little. */
    public static void spawn(Level level, double fromX, double fromY, double fromZ,
                             double toX, double toY, double toZ, boolean started) {
        spawn(level, fromX, fromY, fromZ, toX, toY, toZ, started,
            ModParticles.MISSILE_CONTRAIL.get(), 1.0D);
    }

    /**
     * @param started false on the first client tick; the caller then only records the origin,
     *                which avoids a segment from (0,0,0) to the launch site.
     * @param type    particle type; the custom-missile fuels each have their own colour preset.
     * @param drift   initial backwards speed multiplier; old custom-missile contrails sat still.
     */
    public static void spawn(Level level, double fromX, double fromY, double fromZ,
                             double toX, double toY, double toZ, boolean started,
                             SimpleParticleType type, double drift) {
        if (!level.isClientSide || !started) return;
        // Reference port: no trail when the local player is more than 350 blocks away.
        // (getNearestPlayer ignores spectators, so the distance check is done by hand.)
        if (!hasNearbyPlayer(level, toX, toY, toZ)) return;

        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double ux;
        double uy;
        double uz;
        if (distance > 1.0E-4D) {
            ux = dx / distance;
            uy = dy / distance;
            uz = dz / distance;
        } else {
            // A hovering/interpolating missile still leaves one puff per tick.
            ux = 0.0D;
            uy = -1.0D;
            uz = 0.0D;
        }

        int count = (int) Math.max(1.0D, Math.min(distance, MAX_PER_TICK));
        for (int i = 0; i < count; i++) {
            double back = Math.max(0.0D, distance - i);
            level.addParticle(type,
                toX - ux * back,
                toY - uy * back,
                toZ - uz * back,
                -ux * drift, -uy * drift, -uz * drift);
        }
    }

    private static boolean hasNearbyPlayer(Level level, double x, double y, double z) {
        double maxSqr = MAX_DISTANCE * MAX_DISTANCE;
        for (Player player : level.players()) {
            if (player.distanceToSqr(x, y, z) <= maxSqr) return true;
        }
        return false;
    }
}
