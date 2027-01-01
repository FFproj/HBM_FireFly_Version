package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code EntityMeteor}: a large rock falling from the sky. The port keeps the falling path
 * (weak blocks are cleared on the way) and the impact (explosion + meteorite crater). The 38 old
 * meteor compositions and the natural-strike scheduler are future work; meteors are spawned by
 * the {@code /hbm meteor} command for now.
 */
public class MeteorEntity extends Entity {

    private static final double MAX_FALL = 2.5D;

    public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public static MeteorEntity spawn(ServerLevel level, double x, double y, double z) {
        MeteorEntity meteor = new MeteorEntity(
            org.ffp.hbm1201machine.common.init.ModEntities.METEOR.get(), level);
        meteor.setPos(x, y, z);
        meteor.setDeltaMovement(0.0D, -1.0D, 0.0D);
        level.addFreshEntity(meteor);
        return meteor;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        // Feature gate (分析/1030): discard meteors already in flight without exploding.
        if (!org.ffp.hbm1201machine.common.config.FeatureConfig.meteorsEnabled()) {
            discard();
            return;
        }
        Vec3 motion = getDeltaMovement();
        double vy = Math.max(-MAX_FALL, motion.y - 0.03D);
        setDeltaMovement(motion.x, vy, motion.z);
        clearPath((ServerLevel) level(), blockPosition());
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        if (onGround() || verticalCollision || horizontalCollision) {
            impact((ServerLevel) level());
        }
    }

    private void clearPath(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.is(Blocks.BEDROCK)) continue;
            float hardness = state.getDestroySpeed(level, pos);
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || hardness < 0.3F) {
                level.destroyBlock(pos, false);
            }
        }
    }

    private void impact(ServerLevel level) {
        BlockPos pos = blockPosition();
        level.explode(this, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
            6.0F, Level.ExplosionInteraction.TNT);
        makeCrater(level, pos, level.random);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
            pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 3, 1.0D, 1.0D, 1.0D, 0.0D);
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 0.7F);
        discard();
    }

    /** Simplified old crater: a rubble sphere of meteor blocks. */
    private void makeCrater(ServerLevel level, BlockPos center, RandomSource random) {
        BlockState meteor = ModBlocks.METEOR_BLOCKS.get("block_meteor").get().defaultBlockState();
        BlockState cobble = ModBlocks.METEOR_BLOCKS.get("block_meteor_cobble").get().defaultBlockState();
        BlockState broken = ModBlocks.METEOR_BLOCKS.get("block_meteor_broken").get().defaultBlockState();
        BlockState molten = ModBlocks.METEOR_BLOCKS.get("block_meteor_molten").get().defaultBlockState();
        BlockState treasure = ModBlocks.METEOR_BLOCKS.get("block_meteor_treasure").get().defaultBlockState();
        int radius = 4 + random.nextInt(2);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > radius) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState current = level.getBlockState(pos);
                    if (current.is(Blocks.BEDROCK)) continue;
                    if (pos.getY() > center.getY() + 1) continue;
                    BlockState state;
                    if (dist <= 1.5D) {
                        state = random.nextInt(10) == 0 ? treasure : meteor;
                    } else if (dist <= radius - 1.0D) {
                        state = random.nextBoolean() ? meteor : cobble;
                    } else {
                        state = random.nextBoolean() ? cobble : broken;
                    }
                    if (dist <= 1.0D && random.nextInt(4) == 0) state = molten;
                    level.setBlock(pos, state, 3);
                }
            }
        }
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0D * 4096.0D;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
