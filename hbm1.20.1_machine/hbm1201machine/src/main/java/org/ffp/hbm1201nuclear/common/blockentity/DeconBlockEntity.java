package org.ffp.hbm1201nuclear.common.blockentity;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

import java.util.List;

/**
 * Old {@code TileEntityDecon}: every tick, living entities in the box
 * (-0.5..1.5, y..y+2) lose 0.5 dose and have the radiation effect removed.
 */
public class DeconBlockEntity extends BlockEntity {

    public DeconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DECON.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, DeconBlockEntity be) {
        if (!(level instanceof ServerLevel server)) return;
        AABB box = new AABB(
            pos.getX() - 0.5D, pos.getY(), pos.getZ() - 0.5D,
            pos.getX() + 1.5D, pos.getY() + 2.0D, pos.getZ() + 1.5D);
        List<LivingEntity> entities = server.getEntitiesOfClass(LivingEntity.class, box);
        for (LivingEntity entity : entities) {
            RadiationSystem.addDose(entity, -0.5D);
            entity.removeEffect(ModEffects.RADIATION.get());
        }
    }
}
