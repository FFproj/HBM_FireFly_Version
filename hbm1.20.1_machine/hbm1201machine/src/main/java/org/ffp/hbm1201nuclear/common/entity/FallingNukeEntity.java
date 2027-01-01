package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.common.init.ModEntities;
import org.ffp.hbm1201nuclear.common.nuke.CustomNukeBlast;
import org.ffp.hbm1201nuclear.common.nuke.CustomNukeData;

/**
 * Old {@code EntityFallingNuke}: the {@code custom_fall} upgrade drops the assembled warhead and
 * detonates it where it lands.
 *
 * <p>The old entity rendered the custom nuke model while falling; this port keeps the physics and
 * the smoke trail but leaves the entity invisible (no extra renderer).</p>
 */
public class FallingNukeEntity extends Entity {

    private CustomNukeData.Stats stats = CustomNukeData.Stats.EMPTY;

    public FallingNukeEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static FallingNukeEntity spawn(ServerLevel level, double x, double y, double z,
                                          CustomNukeData.Stats stats) {
        FallingNukeEntity bomb = new FallingNukeEntity(ModEntities.FALLING_NUKE.get(), level);
        bomb.moveTo(x, y, z, 0.0F, 0.0F);
        bomb.stats = stats;
        level.addFreshEntity(bomb);
        return bomb;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        double mx = getDeltaMovement().x * 0.99D;
        double mz = getDeltaMovement().z * 0.99D;
        double my = Math.max(-1.0D, getDeltaMovement().y - 0.05D);
        setDeltaMovement(mx, my, mz);
        this.setPos(getX() + mx, getY() + my, getZ() + mz);

        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 2,
                0.05D, 0.05D, 0.05D, 0.0D);
        }

        BlockPos pos = blockPosition();
        if (!this.level().getBlockState(pos).isAir()) {
            if (this.level() instanceof ServerLevel server) {
                CustomNukeBlast.explode(server, pos, stats);
            }
            discard();
            return;
        }
        if (this.tickCount > 600) {
            discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        stats = new CustomNukeData.Stats(tag.getFloat("tnt"), tag.getFloat("nuke"),
            tag.getFloat("hydro"), tag.getFloat("bale"), tag.getFloat("dirty"),
            tag.getFloat("schrab"), tag.getFloat("sol"), tag.getFloat("euph"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("tnt", stats.tnt());
        tag.putFloat("nuke", stats.nuke());
        tag.putFloat("hydro", stats.hydro());
        tag.putFloat("bale", stats.bale());
        tag.putFloat("dirty", stats.dirty());
        tag.putFloat("schrab", stats.schrab());
        tag.putFloat("sol", stats.sol());
        tag.putFloat("euph", stats.euph());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return true;
    }
}
