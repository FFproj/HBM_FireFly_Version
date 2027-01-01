package org.ffp.hbm1201nuclear.common.nuke;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.explosion.FleijaScheduler;
import org.ffp.hbm1201nuclear.common.explosion.SoliniumScheduler;

/**
 * Old {@code NukeCustom.explodeCustom}: resolves the highest charged stage and runs its blast.
 *
 * <p>Stage priority (community edition): anti-mass &gt; solinium &gt; schrabidium &gt; balefire
 * &gt; thermonuclear &gt; nuclear &gt; conventional. The lower stages spill into the higher ones
 * through {@link CustomNukeData.Stats}, exactly like the old {@code get*Adj} helpers.</p>
 */
public final class CustomNukeBlast {

    private CustomNukeBlast() {}

    public static void explode(Level level, BlockPos pos, CustomNukeData.Stats stats) {
        if (!(level instanceof ServerLevel server)) return;

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
            1.0F, 0.9F + level.getRandom().nextFloat() * 0.1F);

        // Anti-mass: community edition routes this stage through the chaos blast.
        if (stats.euph() > 0) {
            int radius = Math.max(1, (int) stats.euphAdj());
            ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec.builder(ExplosionType.CHAOS)
                .radius(radius)
                .radiation(0.0F)
                .spawnCloud(false)
                .build());
            return;
        }

        // Solinium: the Blue Rinse sphere walker, vegetation only, no fallout.
        if (stats.sol() > 0) {
            SoliniumScheduler.schedule(server, pos, Math.max(1, (int) stats.solAdj()));
            return;
        }

        // Schrabidium: old statFacFleija + Fleija cloud.
        if (stats.schrab() > 0) {
            int radius = Math.max(1, (int) stats.schrabAdj());
            FleijaScheduler.schedule(server, pos, radius,
                ExplosionSpec.builder(ExplosionType.NUKE)
                    .radius(radius)
                    .radiation(0.0F)
                    .entityDamage(12.5D)
                    .spawnCloud(false)
                    .build());
            return;
        }

        // Balefire / antimatter: green flame and digamma instead of plain radiation.
        if (stats.bale() > 0) {
            ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec.builder(ExplosionType.BALEFIRE)
                .radius(Math.max(1, (int) stats.baleAdj()))
                .radiation(0.0F)
                .entityDamage(12.5D)
                .build());
            return;
        }

        // Thermonuclear and nuclear: the standard MK5 column blast. The salted stage extends the
        // old fallout rain; the port's rain scales with the spec radiation, so it is folded into
        // the radiation value instead of a separate fallout addend.
        if (stats.hydro() > 0) {
            int radius = Math.max(1, (int) stats.hydroAdj());
            ExplosionEngine.detonateScheduled(server, pos, nuclearSpec(radius, stats.dirtyAdj() * 0.25F));
            return;
        }
        if (stats.nuke() > 0) {
            int radius = Math.max(1, (int) stats.nukeAdj());
            ExplosionEngine.detonateScheduled(server, pos, nuclearSpec(radius, stats.dirtyAdj()));
            return;
        }

        // Conventional: N²-like above 75, otherwise a plain crater blast.
        if (stats.tnt() >= 75) {
            int radius = Math.max(1, (int) stats.tntAdj());
            ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec.builder(ExplosionType.NUKE)
                .radius(radius)
                .radiation(0.0F)
                .entityDamage(12.5D)
                .build());
        } else if (stats.tnt() > 0) {
            ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec.builder(ExplosionType.STANDARD)
                .radius(stats.tnt())
                .radiation(0.0F)
                .build());
        }
    }

    private static ExplosionSpec nuclearSpec(int radius, float dirty) {
        float radiation = radius * 10.0F;
        if (dirty > 0.0F) {
            radiation *= 1.0F + dirty / 100.0F;
        }
        return ExplosionSpec.builder(ExplosionType.NUKE)
            .radius(radius)
            .radiation(radiation)
            .entityDamage(12.5D)
            .build();
    }
}
