package org.ffp.hbm1201machine.common.turret;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Turret explosions. The old mod's {@code ExplosionVNT} blasts either skipped block damage
 * ({@code Lego.standardExplode}) or broke blocks with {@code BlockProcessorStandard().setNoDrop()}.
 * Vanilla {@code ExplosionInteraction.TNT} always drops the destroyed blocks, which litters the
 * impact area with hundreds of item entities; this helper removes the drops a blast just created
 * so a 30-40 block artillery warhead does not bury the server in item entities.
 */
public final class TurretBlast {

    private TurretBlast() {}

    public static void explode(Level level, @Nullable Entity source, Vec3 pos, float radius,
                               boolean breakBlocks) {
        if (level.isClientSide || radius <= 0.0F) return;
        if (!breakBlocks) {
            level.explode(source, pos.x, pos.y, pos.z, radius, Level.ExplosionInteraction.NONE);
            return;
        }
        AABB box = new AABB(pos, pos).inflate(radius + 2.0D);
        List<ItemEntity> before = level.getEntitiesOfClass(ItemEntity.class, box);
        level.explode(source, pos.x, pos.y, pos.z, radius, Level.ExplosionInteraction.TNT);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (!before.contains(item)) {
                item.discard();
            }
        }
    }
}
