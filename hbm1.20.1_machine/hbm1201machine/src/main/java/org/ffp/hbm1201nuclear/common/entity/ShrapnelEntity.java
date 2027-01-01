package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

import java.util.List;

/**
 * Old {@code EntityShrapnel}, the anti-personnel mine's fragment.
 *
 * <p>Files out with gravity, deals 15 damage on the first living hit and fizzles on a block hit.
 * The old volcanic/watz variants (lava and gas on impact) belonged to other content and are not
 * ported; the plain fragment with the optional flame trail is what the shrapnel mine uses.</p>
 */
public class ShrapnelEntity extends Entity {

    /** Old {@code onImpact}: a flat 15 damage. */
    private static final float DAMAGE = 15.0F;
    private static final double GRAVITY = 0.03D;
    private static final int MAX_AGE = 100;

    private boolean trail;
    private boolean volcanic;

    public ShrapnelEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static ShrapnelEntity spawn(ServerLevel level, double x, double y, double z,
                                       double mx, double my, double mz, boolean trail) {
        return spawn(level, x, y, z, mx, my, mz, trail, false);
    }

    public static ShrapnelEntity spawn(ServerLevel level, double x, double y, double z,
                                       double mx, double my, double mz, boolean trail,
                                       boolean volcanic) {
        ShrapnelEntity shrapnel =
            new ShrapnelEntity(ModEntities.SHRAPNEL.get(), level);
        shrapnel.moveTo(x, y, z, 0.0F, 0.0F);
        shrapnel.setDeltaMovement(mx, my, mz);
        shrapnel.trail = trail;
        shrapnel.volcanic = volcanic;
        level.addFreshEntity(shrapnel);
        return shrapnel;
    }

    /** Old {@code spawnShrapnels}: a radial burst. */
    public static void burst(ServerLevel level, double x, double y, double z, int count) {
        for (int i = 0; i < count; i++) {
            double my = ((level.random.nextFloat() * 0.5F) + 0.5F)
                * (1 + (count / (15 + level.random.nextInt(21))))
                + (level.random.nextFloat() / 50 * count);
            double mx = level.random.nextGaussian() * (1 + (count / 50));
            double mz = level.random.nextGaussian() * (1 + (count / 50));
            spawn(level, x, y, z, mx, my, mz, level.random.nextInt(3) == 0);
        }
    }

    /** Old {@code spawnShrapnelShower}: a directed shower with gaussian deviation. */
    public static void shower(ServerLevel level, double x, double y, double z,
                              double mx, double my, double mz, int count, double deviation) {
        for (int i = 0; i < count; i++) {
            spawn(level,
                x, y, z,
                mx + level.random.nextGaussian() * deviation,
                my + level.random.nextGaussian() * deviation,
                mz + level.random.nextGaussian() * deviation,
                level.random.nextInt(3) == 0);
        }
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.tickCount > MAX_AGE) {
            discard();
            return;
        }

        Vec3 from = position();
        Vec3 motion = getDeltaMovement();
        Vec3 to = from.add(motion);

        if (this.trail && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 1,
                0.0D, 0.0D, 0.0D, 0.0D);
        }

        List<LivingEntity> hit = this.level().getEntitiesOfClass(LivingEntity.class,
            new AABB(from, to).inflate(0.5D));
        if (!hit.isEmpty()) {
            LivingEntity target = hit.get(0);
            target.hurt(this.level().damageSources().thrown(this, null), DAMAGE);
            discard();
            return;
        }

        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            if (this.level() instanceof ServerLevel server) {
                if (this.volcanic) {
                    // Old volcanic fragments leave lava behind on a downward impact.
                    BlockPos hitPos = blockHit.getBlockPos();
                    BlockPos above = hitPos.above();
                    if (server.getBlockState(above).canBeReplaced()) {
                        server.setBlock(above,
                            net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState(), 2);
                    }
                }
                server.sendParticles(ParticleTypes.SMOKE, blockHit.getLocation().x,
                    blockHit.getLocation().y, blockHit.getLocation().z, 3, 0.05D, 0.05D, 0.05D,
                    0.0D);
            }
            discard();
            return;
        }

        setPos(to);
        setDeltaMovement(motion.x * 0.98D, motion.y - GRAVITY, motion.z * 0.98D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.trail = tag.getBoolean("trail");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("trail", this.trail);
    }

    /** Fragments are short-lived; a save/restart simply drops them. */
    @Override
    public boolean save(CompoundTag tag) {
        return false;
    }
}
