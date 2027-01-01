package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.block.LandmineBlock;
import org.ffp.hbm1201nuclear.common.bomb.LandmineSpec;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

import java.util.List;

/**
 * Old {@code TileEntityLandmine}.
 *
 * <p>The old logic is kept as-is: the mine needs air above, it primes itself once no living
 * entity is inside the doubled trigger box, and from then on any living entity inside the normal
 * box detonates it. Water animals and ambient creatures (bats) are ignored.</p>
 */
public class LandmineBlockEntity extends BlockEntity {

    private boolean primed;

    public LandmineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LANDMINE.get(), pos, state);
    }

    public boolean isPrimed() {
        return primed;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, LandmineBlockEntity be) {
        if (!(level instanceof ServerLevel server)) return;
        if (!(state.getBlock() instanceof LandmineBlock mine)) return;
        // Old updateEntity: a block above the mine blocks the trigger entirely.
        if (!server.getBlockState(pos.above()).isAir()) return;

        LandmineSpec spec = mine.spec();
        double range = spec.range();
        double height = spec.height();
        if (!be.primed) {
            range *= 2.0D;
            height *= 2.0D;
        }

        AABB box = new AABB(
            pos.getX() - range, pos.getY() - height, pos.getZ() - range,
            pos.getX() + 1.0D + range, pos.getY() + height, pos.getZ() + 1.0D + range);
        List<LivingEntity> entities = server.getEntitiesOfClass(LivingEntity.class, box);
        boolean occupied = false;
        for (LivingEntity entity : entities) {
            if (entity instanceof WaterAnimal || entity instanceof AmbientCreature) continue;
            occupied = true;
            break;
        }

        if (!be.primed) {
            // Old: primes only when nothing is inside the (doubled) box, so the placer can leave.
            if (!occupied) {
                be.primed = true;
                be.setChanged();
                server.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, ModSounds.TECH_BOOP.get(), SoundSource.BLOCKS,
                    0.6F, 1.4F);
            }
            return;
        }

        if (occupied) {
            mine.explode(server, pos);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("primed", primed);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        primed = tag.getBoolean("primed");
    }
}
