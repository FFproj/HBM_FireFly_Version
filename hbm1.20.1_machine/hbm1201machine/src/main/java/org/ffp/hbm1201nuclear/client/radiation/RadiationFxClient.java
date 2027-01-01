package org.ffp.hbm1201nuclear.client.radiation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.network.RadiationFxPacket;

/**
 * Client side of {@link RadiationFxPacket}: reproduces the old {@code ClientProxy} handlers for
 * {@code vomit} and {@code sweat}.
 *
 * <p>Old vomit: from the eye position, 25 blood block-dust particles fired along the look vector
 * with {@code (look + gaussian * 0.2) * 0.2} velocity. The old green normal-vomit variant is
 * retired on request (2026-11-14). Old sweat: one redstone dust particle anywhere inside the
 * entity's bounding box expanded by 0.2.</p>
 *
 * <p>Vanilla block-crack particles are shorter-lived than the old 150-200 tick dust; the material
 * and the spray direction match.</p>
 */
public final class RadiationFxClient {

    private RadiationFxClient() {}

    public static void handle(RadiationFxPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Entity entity = level.getEntity(msg.entityId());
        if (!(entity instanceof LivingEntity living)) return;

        switch (msg.mode()) {
            case RadiationFxPacket.VOMIT_BLOOD -> vomit(level, living, msg.count());
            case RadiationFxPacket.SWEAT -> sweat(level, living, msg.count());
            default -> { }
        }
    }

    private static void vomit(ClientLevel level, LivingEntity entity, int count) {
        RandomSource random = level.random;
        Vec3 look = entity.getLookAngle();
        double x = entity.getX();
        // Old: posY - yOffset + eyeHeight, plus one block for players (getEyeY is the 1.20.1
        // equivalent of posY - yOffset + eyeHeight).
        double y = entity.getEyeY() + (entity instanceof Player ? 1.0D : 0.0D);
        double z = entity.getZ();
        BlockState state = Blocks.REDSTONE_BLOCK.defaultBlockState();

        for (int i = 0; i < count; i++) {
            double vx = (look.x + random.nextGaussian() * 0.2D) * 0.2D;
            double vy = (look.y + random.nextGaussian() * 0.2D) * 0.2D;
            double vz = (look.z + random.nextGaussian() * 0.2D) * 0.2D;
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), x, y, z, vx, vy, vz);
        }
    }

    private static void sweat(ClientLevel level, LivingEntity entity, int count) {
        RandomSource random = level.random;
        AABB box = entity.getBoundingBox();
        for (int i = 0; i < count; i++) {
            double x = box.minX - 0.2D + (box.maxX - box.minX + 0.4D) * random.nextDouble();
            double y = box.minY + (box.maxY - box.minY + 0.2D) * random.nextDouble();
            double z = box.minZ - 0.2D + (box.maxZ - box.minZ + 0.4D) * random.nextDouble();
            level.addParticle(
                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                x, y, z, 0.0D, 0.0D, 0.0D);
        }
    }
}
