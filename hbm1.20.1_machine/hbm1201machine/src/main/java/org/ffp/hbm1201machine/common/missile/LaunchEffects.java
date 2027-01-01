package org.ffp.hbm1201machine.common.missile;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;

/**
 * Shared launch feedback for every pad/table: the old {@code weapon.missileTakeOff} sound plus
 * the takeoff cloud. The cloud uses the batched particles (one object carries six or ten quads),
 * so the bulk of the plume is a handful of objects instead of 54 single-quad particles:
 * 14 smoke plumes around the ring, 8 orange flame puffs and 14 small sparks.
 */
public final class LaunchEffects {

    private LaunchEffects() {
    }

    public static void playTakeoff(Level level, BlockPos pos) {
        level.playSound(null, pos, ModSounds.MISSILE_TAKEOFF.get(), SoundSource.BLOCKS,
            2.0F, 1.0F);
        if (!(level instanceof ServerLevel server)) return;
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.2D;
        double cz = pos.getZ() + 0.5D;

        for (int i = 0; i < 14; i++) {
            double angle = server.random.nextDouble() * Math.PI * 2.0D;
            double radius = 1.0D + server.random.nextDouble() * 2.0D;
            server.sendParticles(ModParticles.SOYUZ_SMOKE.get(),
                cx + Math.cos(angle) * radius, cy, cz + Math.sin(angle) * radius,
                1, 0.05D, 0.05D, 0.05D, 0.02D);
        }
        server.sendParticles(ModParticles.MISSILE_CONTRAIL.get(), cx, cy + 0.3D, cz,
            8, 0.8D, 0.5D, 0.8D, 0.05D);
        server.sendParticles(ModParticles.SOYUZ_FLAME.get(), cx, cy + 0.3D, cz,
            14, 0.8D, 0.5D, 0.8D, 0.03D);
    }
}
