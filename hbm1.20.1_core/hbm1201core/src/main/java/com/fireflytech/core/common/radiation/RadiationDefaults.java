package com.fireflytech.core.common.radiation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.hazard.HazardRegistry;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.radiation.RadiationSystem;
import com.fireflytech.core.common.config.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The core's once-per-second radiation pass, matching the old
 * {@code EntityEffectHandler} / {@code updateLivingInventory} loop:
 *
 * <ol>
 *   <li>hazard table on players, living entities and dropped items;</li>
 *   <li>field + nether ambient → environmental buffer and dose (hazmat attenuation);</li>
 *   <li>content {@link com.fireflytech.core.api.radiation.RadiationEffect}s, then the built-in
 *       sickness stages unless claimed;</li>
 *   <li>rotate the environmental buffer;</li>
 *   <li>spread/decay the chunk field (entities first, then decay — the old tick order).</li>
 * </ol>
 *
 * <p>Content modules keep their visual/HUD work (particles, packets) in their own pass; core owns
 * everything that changes dose or the field. A core-only game therefore has working radiation
 * without the nuclear module.</p>
 */
public final class RadiationDefaults {

    /** Ticks between passes (~1s at 20 TPS); the old per-tick rates are already per-second. */
    public static final int PASS_TICKS = 20;

    private RadiationDefaults() {}

    /** Called once per server tick for every level; gates itself to one pass per second. */
    public static void tick(ServerLevel level, int serverTick) {
        if (!Config.radiationEnabled || serverTick % PASS_TICKS != 0) return;
        applyHazards(level);
        if (Config.radiationChunkField) {
            RadiationSavedData data = RadiationSavedData.peek(level);
            if (data != null) {
                // Only loaded chunks spread/decay; unloaded ones were written to chunk NBT on
                // unload and are frozen there until they load again (old receiveChunkUnload).
                data.spreadTick(chunk -> level.isLoaded(
                    new BlockPos(chunk.getMinBlockX(), 0, chunk.getMinBlockZ())));
            }
        }
    }

    private static void applyHazards(ServerLevel level) {
        // Players first and explicitly: ServerLevel#getAllEntities is not guaranteed to include
        // them on every version, and the HUD sync is player-only anyway. Copied because a dying
        // player drops its inventory during the pass.
        for (ServerPlayer player : List.copyOf(level.players())) {
            HazardRegistry.applyToInventory(player);
            passEntity(level, player);
        }

        // Snapshot before iterating. getAllEntities() is a live view over the entity lookup (a
        // fastutil open-addressing map) whose iterator is not fail-fast: radiation deaths spawn
        // item entities and hazardous drops discard themselves inside this loop, and a rehash
        // under the iterator makes it spin forever, hanging the whole server tick.
        List<Entity> entities = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            entities.add(entity);
        }

        for (Entity entity : entities) {
            if (entity.isRemoved()) continue; // discarded earlier in this same pass
            if (entity instanceof Player) continue; // already handled above
            if (entity instanceof ItemEntity item) {
                HazardRegistry.applyToDrop(item);
                continue;
            }
            if (!(entity instanceof LivingEntity living) || living.isDeadOrDying()) continue;

            // Old updateLivingInventory: hands + armor for every living entity. Hazard sinks still
            // run for immune mobs (hot/explosive gear must work), but radiation is skipped below.
            HazardRegistry.applyToHolder(living);
            if (RadiationSystem.isImmune(living)) {
                // The old EntityEffectHandler rotated the buffer for every living entity, immune
                // or not; an immune entity's silent pass reports 0.
                RadiationBuffer.rotate(living);
                continue;
            }
            passEntity(level, living);
        }
    }

    /** Field exposure + sickness + buffer for one non-immune living entity. */
    private static void passEntity(ServerLevel level, LivingEntity entity) {
        double ambient = exposeToField(level, entity);

        double dose = RadiationSystem.dose(entity);
        boolean handled = RadiationSystem.applyEffects(level, entity, dose, ambient);
        if (!handled) {
            RadiationEffects.apply(entity, entity.getRandom());
        }
        RadiationBuffer.rotate(entity);
    }

    /**
     * Field → environmental buffer and dose for one entity, without the sickness pass or the
     * buffer rotation. Used by the per-second pass and by the {@code /hbm radiation} self-test.
     *
     * <p>The old {@code contaminate()} added the raw amount to {@code radEnv} before armor
     * attenuation and before the creative/age checks, so the geiger/dosimeter reading is the
     * unprotected rate and is visible even when the holder is exempt from the dose.</p>
     *
     * @return the ambient field used, in RAD/s
     */
    public static double exposeToField(ServerLevel level, LivingEntity entity) {
        double ambient = ambientAt(level, entity.blockPosition());
        if (ambient <= 0.0D) return 0.0D;

        RadiationBuffer.add(entity, ambient);
        if (entity instanceof Player player && RadiationImmunity.doseExempt(player)) {
            return ambient;
        }
        double attenuation = entity instanceof Player ? HazmatRegistry.attenuation(entity) : 1.0D;
        RadiationSystem.addDose(entity, ambient * attenuation);
        return ambient;
    }

    /** Field at a position, with the old nether floor. */
    public static double ambientAt(ServerLevel level, BlockPos pos) {
        double ambient = RadiationSystem.doseRate(level, pos);
        if (level.dimension() == Level.NETHER && ambient < Config.radiationNetherAmbient) {
            ambient = Config.radiationNetherAmbient;
        }
        return ambient;
    }
}
