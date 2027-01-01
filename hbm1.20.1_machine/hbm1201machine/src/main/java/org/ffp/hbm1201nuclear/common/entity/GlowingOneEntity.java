package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201nuclear.common.init.ModEntities;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import com.fireflytech.core.common.radiation.RadiationExposure;

/**
 * Old {@code EntityGlowingOne}: a heavily irradiated zombie (250 HP, 10 damage, 2 armor, 10 armor
 * toughness, 5 knockback resistance).
 *
 * <p>Every tick it radiates a 16-block sphere (old {@code ContaminationUtil.radiate(..., 16, 50)}
 * — {@code 50 / resistance / distance²}) and heals other zombies by {@code 0.02 × (16 − dist)}.
 * Nukes call {@link #convertInRadius} on every normal zombie within 1.5 × the blast radius,
 * which replaces it in place (position, rotation and baby flag kept) exactly like the old
 * {@code convertToGlow}. Being a {@link Zombie}, the entity is already radiation immune.</p>
 */
public class GlowingOneEntity extends Zombie {

    /** Old {@code effectRadius}. */
    public static final int EFFECT_RADIUS = 16;

    public GlowingOneEntity(EntityType<? extends GlowingOneEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
            .add(Attributes.MAX_HEALTH, 250.0D)
            .add(Attributes.ATTACK_DAMAGE, 10.0D)
            .add(Attributes.ARMOR, 2.0D)
            .add(Attributes.ARMOR_TOUGHNESS, 10.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 5.0D);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            aura();
            healZombies();
        }
        super.tick();
    }

    private AABB auraBox() {
        return this.getBoundingBox().inflate(EFFECT_RADIUS);
    }

    /** Old onLivingUpdate radiation pulse. */
    private void aura() {
        double r = EFFECT_RADIUS;
        double amount = 50.0D;
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, auraBox())) {
            double dx = entity.getX() - this.getX();
            double dy = entity.getEyeY() - this.getY();
            double dz = entity.getZ() - this.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance <= 0.0D || distance >= r) continue;
            double resistance = lineResistance(dx / distance, dy / distance, dz / distance,
                distance);
            if (resistance < 1.0D) resistance = 1.0D;
            RadiationExposure.contaminate(entity, amount / resistance / (distance * distance));
        }
    }

    /** Old: nearby zombies (itself included) are healed. */
    private void healZombies() {
        for (Zombie zombie : this.level().getEntitiesOfClass(Zombie.class, auraBox())) {
            double dx = zombie.getX() - this.getX();
            double dy = zombie.getEyeY() - this.getY();
            double dz = zombie.getZ() - this.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance < EFFECT_RADIUS) {
                zombie.heal((float) (0.02D * (EFFECT_RADIUS - distance)));
            }
        }
    }

    private double lineResistance(double dx, double dy, double dz, double distance) {
        double resistance = 1.0D;
        for (int l = 1; l < distance; l++) {
            resistance += this.level().getBlockState(net.minecraft.core.BlockPos.containing(
                this.getX() + dx * l, this.getY() + dy * l, this.getZ() + dz * l))
                .getDestroySpeed(this.level(), net.minecraft.core.BlockPos.containing(
                    this.getX() + dx * l, this.getY() + dy * l, this.getZ() + dz * l));
        }
        return resistance;
    }

    /** Old {@code convertInRadiusToGlow}. @return how many zombies were converted. */
    public static int convertInRadius(ServerLevel level, double x, double y, double z,
                                      double radius) {
        int converted = 0;
        AABB box = new AABB(x, y, z, x, y, z).inflate(radius);
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, box)) {
            if (zombie instanceof GlowingOneEntity) continue;
            double dx = zombie.getX() - x;
            double dy = zombie.getEyeY() - y;
            double dz = zombie.getZ() - z;
            if (dx * dx + dy * dy + dz * dz >= radius * radius) continue;
            convert(level, zombie);
            converted++;
        }
        return converted;
    }

    /**
     * Old {@code dropLoot}: one {@code cap_rad} per level of looting (at least one). The old
     * entity had no XP override, so the vanilla zombie XP stays.
     */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(new ItemStack(ModItems.CAP_RAD.get(), Math.max(1, looting)));
    }

    /** Old {@code convertToGlow}: baby flag, position and rotation are preserved. */
    public static GlowingOneEntity convert(ServerLevel level, Zombie zombie) {
        if (zombie instanceof GlowingOneEntity) return null;
        GlowingOneEntity glow =
            new GlowingOneEntity(ModEntities.GLOWING_ONE.get(), level);
        glow.setBaby(zombie.isBaby());
        glow.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(),
            zombie.getYRot(), zombie.getXRot());
        if (!zombie.isRemoved()) {
            level.addFreshEntity(glow);
        }
        zombie.discard();
        return glow;
    }
}
