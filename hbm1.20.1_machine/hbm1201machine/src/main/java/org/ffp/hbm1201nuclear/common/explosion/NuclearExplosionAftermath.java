package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import com.fireflytech.core.api.explosion.ExplosionAftermath;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.explosion.ScheduledNukeExplosion;
import org.ffp.hbm1201nuclear.common.entity.FalloutDryingEntity;
import org.ffp.hbm1201nuclear.common.entity.FalloutRainEntity;
import org.ffp.hbm1201nuclear.common.entity.GlowingOneEntity;

/**
 * Nuclear aftermath for the core explosion engine: the old water-evaporate pre-pass, the glowing
 * one conversion and the fallout-rain entity.
 *
 * <p>The core only supplies the generic crater/damage/field; these three effects need nuclear
 * blocks and entities. Returning {@code true} from {@link #onCraterComplete} tells the core that
 * the rain entity owns the fallout field (the core then skips its own deposit).</p>
 */
public final class NuclearExplosionAftermath implements ExplosionAftermath {

    public static final NuclearExplosionAftermath INSTANCE = new NuclearExplosionAftermath();

    private NuclearExplosionAftermath() {}

    @Override
    public void onInstantBlast(ServerLevel level, BlockPos center, ExplosionSpec spec) {
        // Old ExplosionNukeSmall spawned its rain immediately; no separate field deposit.
        FalloutRainEntity.spawnFor(level, center, spec.radius());
    }

    @Override
    public void onCraterStart(ServerLevel level, BlockPos center, float radius,
                              ExplosionSpec spec, boolean balefire) {
        int length = Math.max(1, Math.round(radius));
        if (Config.explosionFalloutWater) {
            FalloutDryingEntity.spawnEvaporate(level, center, length + 16);
        }
        if (ScheduledNukeExplosion.wantsFallout(spec, balefire)) {
            GlowingOneEntity.convertInRadius(level,
                center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D,
                length * 1.5D);
        }
    }

    @Override
    public boolean onCraterComplete(ServerLevel level, BlockPos center, float radius,
                                    ExplosionSpec spec, boolean balefire,
                                    int earlyFieldChunkRadius) {
        if (!ScheduledNukeExplosion.wantsFallout(spec, balefire)) return false;
        FalloutRainEntity rain = FalloutRainEntity.spawnFor(level, center, radius,
            ScheduledNukeExplosion.falloutRadiation(spec, balefire));
        if (rain != null && earlyFieldChunkRadius > 0) {
            // The centre was already deposited at start(); the rain only fills R..1.25R.
            rain.setFieldInnerRadiusChunks(earlyFieldChunkRadius);
        }
        return rain != null;
    }
}
