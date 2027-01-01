package org.ffp.hbm1201machine.common.entity;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModSounds;

/**
 * Old {@code EntitySpear}: the digamma lance falls over the meltdown crater, pulses digamma while
 * falling, then bursts after 100 ground ticks and turns the surface into digamma debris.
 */
public class DigammaSpearEntity extends Entity {

    private int ticksInGround;

    public DigammaSpearEntity(EntityType<? extends DigammaSpearEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public DigammaSpearEntity(Level level, double x, double y, double z) {
        this(org.ffp.hbm1201machine.common.init.ModEntities.DIGAMMA_SPEAR.get(), level);
        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (!(level() instanceof ServerLevel server)) return;

        if (ticksInGround <= 0) {
            setDeltaMovement(0.0D, -0.2D, 0.0D);
            move(MoverType.SELF, getDeltaMovement());
            if (onGround() || !server.getBlockState(blockPosition().below()).isAir()) {
                ticksInGround = 1;
                setDeltaMovement(Vec3.ZERO);
            } else if (tickCount % 10 == 0) {
                double ix = getX() + random.nextGaussian() * 25.0D;
                double iz = getZ() + random.nextGaussian() * 25.0D;
                RadiationSystem.pulseArea(server, new BlockPos((int) ix, (int) getY(), (int) iz),
                    200.0D, 5.0D);
                server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ix, getY() + 1, iz,
                    8, 1.0D, 1.0D, 1.0D, 0.02D);
            }
            return;
        }

        ticksInGround++;
        if (ticksInGround % 5 == 0) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                getX() + random.nextGaussian(), getY() + 2, getZ() + random.nextGaussian(),
                4, 1.0D, 1.0D, 1.0D, 0.02D);
        }
        if (ticksInGround > 100) {
            burst(server);
            discard();
        }
    }

    private void burst(ServerLevel server) {
        BlockPos center = blockPosition();
        RadiationSystem.pulseArea(server, center, 5_000.0D, 16.0D);
        server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
            getX(), getY() + 2, getZ(), 200, 6.0D, 6.0D, 6.0D, 0.05D);
        server.playSound(null, center, ModSounds.RBMK_EXPLOSION.get(),
            SoundSource.BLOCKS, 20.0F, 0.5F);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (dx * dx + dz * dz > 36) continue;
                BlockPos pos = center.offset(dx, 0, dz);
                for (int dy = 3; dy >= -3; dy--) {
                    BlockPos probe = pos.above(dy);
                    if (!server.getBlockState(probe).isAir()) {
                        server.setBlockAndUpdate(probe,
                            ModBlocks.PRIBRIS_DIGAMMA.get().defaultBlockState());
                        break;
                    }
                }
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ticksInGround = tag.getInt("ticksInGround");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("ticksInGround", ticksInGround);
    }
}
