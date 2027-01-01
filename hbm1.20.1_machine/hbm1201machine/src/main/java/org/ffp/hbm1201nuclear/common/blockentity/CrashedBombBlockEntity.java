package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.fireflytech.core.common.radiation.RadiationExposure;
import org.ffp.hbm1201nuclear.common.block.CrashedBombBlock;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityCrashedBomb}: every other tick the dud contaminates living entities in its
 * radius (balefire 1.0 / 15 blocks, nuke 0.25 / 10, salted 0.5 / 10; conventional none).
 */
public class CrashedBombBlockEntity extends BlockEntity {

    public CrashedBombBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRASHED_BOMB.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            CrashedBombBlockEntity be) {
        if (level.isClientSide) return;
        if (level.getGameTime() % 2L != 0L) return;
        if (!(state.getBlock() instanceof CrashedBombBlock dud)) return;

        double base;
        double range;
        switch (dud.type()) {
            case BALEFIRE -> {
                base = 1.0D;
                range = 15.0D;
            }
            case NUKE -> {
                base = 0.25D;
                range = 10.0D;
            }
            case SALTED -> {
                base = 0.5D;
                range = 10.0D;
            }
            default -> {
                return;
            }
        }

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
            new AABB(x - range, y - range, z - range, x + range, y + range, z + range))) {
            double distance = Math.sqrt(entity.distanceToSqr(x, y, z));
            if (distance > range) continue;
            float intensity = (float) (1.0D - distance / range);
            RadiationExposure.contaminate(entity, base * intensity);
        }
    }
}
