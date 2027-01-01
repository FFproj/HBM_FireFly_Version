package org.ffp.hbm1201nuclear.common.entity;

import com.mojang.math.Transformation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler;

/**
 * Old {@code EntityFireworks}: one rising letter of the fireworks display.
 *
 * <p>Rises three blocks per tick with a flame/smoke trail, bursts after 30 ticks into firework
 * sparks, then leaves the letter in the sky as a vanilla text display for four seconds. The old
 * client-side {@code ParticleLetter} font particle is replaced by that text display, which removes
 * the custom renderer and works for every client.</p>
 */
public class FireworksRocketEntity extends Entity {

    private static final int RISE_TICKS = 30;
    private static final int LETTER_TICKS = 80;
    private static final String TAG_COLOR = "color";
    private static final String TAG_CHAR = "char";

    public FireworksRocketEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static FireworksRocketEntity spawn(ServerLevel level, double x, double y, double z,
                                              int color, int character) {
        FireworksRocketEntity rocket = new FireworksRocketEntity(
            org.ffp.hbm1201nuclear.common.init.ModEntities.FIREWORK_ROCKET.get(), level);
        rocket.moveTo(x, y, z, 0.0F, 0.0F);
        rocket.entityData.set(DATA_COLOR, color);
        rocket.entityData.set(DATA_CHAR, character);
        level.addFreshEntity(rocket);
        return rocket;
    }

    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_COLOR =
        net.minecraft.network.syncher.SynchedEntityData.defineId(
            FireworksRocketEntity.class,
            net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_CHAR =
        net.minecraft.network.syncher.SynchedEntityData.defineId(
            FireworksRocketEntity.class,
            net.minecraft.network.syncher.EntityDataSerializers.INT);

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_COLOR, 0xFF0000);
        this.entityData.define(DATA_CHAR, (int) 'A');
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        this.setPos(getX(), getY() + 3.0D, getZ());
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 1,
                0.0D, -0.3D, 0.0D, 0.0D);
            server.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 1,
                0.0D, -0.2D, 0.0D, 0.0D);
            if (this.tickCount > RISE_TICKS) {
                burst(server);
            }
        }
    }

    private void burst(ServerLevel server) {
        int color = this.entityData.get(DATA_COLOR);
        int character = this.entityData.get(DATA_CHAR);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST,
            SoundSource.PLAYERS, 20.0F, 1.0F + this.random.nextFloat() * 0.2F);
        server.sendParticles(ParticleTypes.FIREWORK, getX(), getY(), getZ(), 50,
            0.4D, 0.4D, 0.4D, 0.1D);
        spawnLetter(server, color, character);
        this.discard();
    }

    private void spawnLetter(ServerLevel level, int color, int character) {
        net.minecraft.world.entity.Display.TextDisplay display =
            EntityType.TEXT_DISPLAY.create(level);
        if (display == null) return;
        display.moveTo(getX(), getY(), getZ(), 0.0F, 0.0F);

        Component text = Component.literal(String.valueOf((char) character))
            .withStyle(style -> style.withColor(color & 0xFFFFFF));
        CompoundTag tag = new CompoundTag();
        tag.putString("text", Component.Serializer.toJson(text));
        tag.putString("billboard", "center");
        tag.putBoolean("see_through", true);
        tag.putInt("background", 0);
        tag.putInt("text_opacity", -1);
        Transformation transformation = new Transformation(new Vector3f(),
            new Quaternionf(), new Vector3f(4.0F, 4.0F, 4.0F), new Quaternionf());
        Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, transformation)
            .result().ifPresent(encoded -> tag.put("transformation", encoded));
        display.load(tag);

        level.addFreshEntity(display);
        MultiBombScheduler.after(level, LETTER_TICKS, display::discard);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_COLOR, tag.getInt(TAG_COLOR));
        this.entityData.set(DATA_CHAR, tag.getInt(TAG_CHAR));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt(TAG_COLOR, this.entityData.get(DATA_COLOR));
        tag.putInt(TAG_CHAR, this.entityData.get(DATA_CHAR));
    }

    /** Pure visual: never keep it across a save/restart. */
    @Override
    public boolean save(CompoundTag tag) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return true;
    }
}
