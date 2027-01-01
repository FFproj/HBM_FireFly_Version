package org.ffp.hbm1201nuclear.common.radiation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import com.fireflytech.core.api.radiation.RadiationEffect;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

/**
 * Nuclear content hook for the radiation pass: the old creeper transformation
 * (1/3 nuclear creeper, otherwise 100 magic damage) at 200+ rads.
 *
 * <p>Returns {@code true} to claim the entity, matching the old code's early return — a creeper
 * never also receives the generic nausea/weakness rolls in the same pass.</p>
 */
public final class NuclearRadiationEffects implements RadiationEffect {

    public static final NuclearRadiationEffects INSTANCE = new NuclearRadiationEffects();

    private NuclearRadiationEffects() {}

    @Override
    public boolean onSecond(ServerLevel level, LivingEntity entity, double dose, double doseRate) {
        if (entity.getClass() != Creeper.class || dose < 200.0D) return false;
        if (entity.getRandom().nextInt(3) == 0) {
            ((Creeper) entity).convertTo(ModEntities.NUCLEAR_CREEPER.get(), false);
        } else {
            entity.hurt(entity.damageSources().magic(), 100.0F);
        }
        return true;
    }
}
