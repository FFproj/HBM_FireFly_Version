package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code EntityNukeTorex} — "Toroidial Convection Simulation Explosion Effect". The server only
 * keeps the entity alive for its lifetime; every cloudlet is simulated on the client, so the cloud
 * costs no packets after the initial spawn.
 *
 * <p>Port notes: every spawn block is the old one — 10 mushroom puffs/tick, tick·5 shock puffs,
 * 2 ring puffs and 160 condensation puffs/tick in two phases. Only the shock ring
 * ({@code nuke.shockPuffs}) and the total billboard count ({@code nuke.cloudletBudget}) are
 * capped; the old Torex was unbounded and could exceed 40k live billboards. The motion, colour,
 * greying, alpha and lifetime maths are the 1.7.10 ones.</p>
 */
public class NukeTorexEntity extends Entity {

    private static final EntityDataAccessor<Float> DATA_SCALE =
        SynchedEntityData.defineId(NukeTorexEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TYPE =
        SynchedEntityData.defineId(NukeTorexEntity.class, EntityDataSerializers.INT);

    /** Old spawn rates; only the shock ring and the total are budgeted (old Torex was unbounded). */
    private static final int MUSHROOM_PER_TICK = 10;
    private static final int RING_PER_TICK = 2;
    /** Old condensation block: 20 angles × 4 layers, spawned twice per tick. */
    private static final int CONDENSATION_BURST = 20;
    private static final int CONDENSATION_LAYERS = 4;

    public double coreHeight = 3.0D;
    public double convectionHeight = 3.0D;
    public double torusWidth = 3.0D;
    public double rollerSize = 1.0D;
    public double heat = 1.0D;
    public final List<Cloudlet> cloudlets = new ArrayList<>();

    private double lastSpawnY = -1.0D;

    /** Old client flags: the nuke sound plays once, then the camera shakes once. */
    public boolean didPlaySound;
    public boolean didShake;

    /**
     * Density multiplier driven by the vanilla particle setting (1.0 all, 0.5 decreased,
     * 0.25 minimal). The old Torex ignored {@code gameSettings.particleSetting}; this is a
     * deliberate 1.20.1 adaptation so the cloud has a player-facing performance knob.
     */
    public static float clientQuality = 1.0F;

    /** Last client simulation step cost, reported by the renderer's once-per-second stats line. */
    public long lastTickNanos;

    public NukeTorexEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static NukeTorexEntity spawn(ServerLevel level, double x, double y, double z,
                                        float radius) {
        double x01 = radius * 0.01D;
        double curve = Math.sqrt(x01 + 1.0D / ((x01 + 2.0D) * (x01 + 2.0D)))
            - 1.0D / (x01 + 2.0D);
        float scale = Mth.clamp((float) (curve * 1.5D), 0.5F, 5.0F);

        NukeTorexEntity torex = new NukeTorexEntity(ModEntities.NUKE_TOREX.get(), level);
        torex.setScale(scale);
        torex.setTorexType(0);
        torex.moveTo(x, y, z, 0.0F, 0.0F);
        level.addFreshEntity(torex);
        return torex;
    }

    public void setScale(float scale) {
        this.entityData.set(DATA_SCALE, scale);
    }

    public float getScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public void setTorexType(int type) {
        this.entityData.set(DATA_TYPE, type);
    }

    public int getTorexType() {
        return this.entityData.get(DATA_TYPE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1.0F);
        this.entityData.define(DATA_TYPE, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            long start = System.nanoTime();
            tickClient();
            this.lastTickNanos = System.nanoTime() - start;
        } else if (this.tickCount > getMaxAge()) {
            discard();
        }
    }

    private void tickClient() {
        double s = 1.5D;
        double cs = 1.5D;
        int maxAge = getMaxAge();
        float quality = NuclearConfig.particleQuality
            ? Mth.clamp(clientQuality, 0.125F, 1.0F) : 1.0F;
        int configuredBudget = NuclearConfig.torexCloudletBudget;
        int budget = configuredBudget <= 0
            ? Integer.MAX_VALUE : Math.max(1, (int) (configuredBudget * quality));

        // Old {@code worldObj.lastLightningBolt = 2} for the first 100 ticks: the fireball lights
        // the whole sky. ClientLevel overrides this; Level's no-op keeps the server side harmless.
        if (this.tickCount < 100) {
            this.level().setSkyFlashTime(2);
        }

        if (this.lastSpawnY == -1.0D) {
            this.lastSpawnY = getY() - 3.0D;
        }

        // --- mushroom stem puffs -------------------------------------------------
        int ground = Math.max(this.level().getHeight(Heightmap.Types.WORLD_SURFACE,
            Mth.floor(getX()), Mth.floor(getZ())) - 3, 1);
        double moveSpeed = 0.5D;
        if (Math.abs(ground - this.lastSpawnY) < moveSpeed) {
            this.lastSpawnY = ground;
        } else {
            this.lastSpawnY += moveSpeed * Math.signum(ground - this.lastSpawnY);
        }

        double range = (this.torusWidth - this.rollerSize) * 0.25D;
        double simSpeed = getSimulationSpeed();
        int toSpawn = (int) Math.ceil(MUSHROOM_PER_TICK * simSpeed * simSpeed * quality);
        int lifetime = Math.min(this.tickCount * this.tickCount + 200, maxAge - this.tickCount + 200);

        for (int i = 0; i < toSpawn && this.cloudlets.size() < budget; i++) {
            Cloudlet cloud = new Cloudlet(
                getX() + this.random.nextGaussian() * range,
                this.lastSpawnY,
                getZ() + this.random.nextGaussian() * range,
                (float) (this.random.nextDouble() * Math.PI * 2.0D), lifetime, TorexType.STANDARD);
            cloud.setScale(1.0F + this.tickCount * 0.005F * (float) cs, 5.0F * (float) cs);
            this.cloudlets.add(cloud);
        }

        // --- ground shock ring ---------------------------------------------------
        // Old count is ticksExisted * 5 (up to 745 puffs per tick); capped for frame time.
        if (this.tickCount < 150) {
            int count = (int) (Math.min(this.tickCount * 5, NuclearConfig.torexShockPuffs)
                * quality);
            int shockLife = Math.max(300 - this.tickCount * 20, 50);
            for (int i = 0; i < count && this.cloudlets.size() < budget; i++) {
                double radius = (this.tickCount * 1.5D + this.random.nextDouble()) * 1.5D;
                float angle = (float) (Math.PI * 2.0D * this.random.nextDouble());
                double px = getX() + radius * Math.cos(angle);
                double pz = getZ() + radius * Math.sin(angle);
                double py = this.level().getHeight(Heightmap.Types.WORLD_SURFACE,
                    Mth.floor(px) + 1, Mth.floor(pz));
                Cloudlet cloud = new Cloudlet(px, py, pz, angle, shockLife, TorexType.SHOCK);
                cloud.setScale(7.0F, 2.0F).setMotion(this.tickCount > 15 ? 0.75D : 0.0D);
                this.cloudlets.add(cloud);
            }
        }

        // --- top torus -----------------------------------------------------------
        if (this.tickCount < 130 * s) {
            // Old code multiplies the (already local) lifetime by the scale for ring puffs.
            int ringLifetime = (int) (lifetime * s);
            int ringCount = Math.max(1, Math.round(RING_PER_TICK * quality));
            for (int i = 0; i < ringCount && this.cloudlets.size() < budget; i++) {
                Cloudlet cloud = new Cloudlet(getX(), getY() + this.coreHeight, getZ(),
                    (float) (this.random.nextDouble() * Math.PI * 2.0D), ringLifetime, TorexType.RING);
                cloud.setScale(1.0F + this.tickCount * 0.0025F * (float) (cs * cs),
                    3.0F * (float) (cs * cs));
                this.cloudlets.add(cloud);
            }
        }

        // --- condensation clouds -------------------------------------------------
        // Lower collar from tick 195, upper collar from tick 300; both stop at tick 900.
        if (this.tickCount > 130 * s && this.tickCount < 600 * s) {
            spawnCondensation(false, s, cs, budget, quality);
        }
        if (this.tickCount > 200 * s && this.tickCount < 600 * s) {
            spawnCondensation(true, s, cs, budget, quality);
        }

        for (Cloudlet cloud : this.cloudlets) {
            cloud.update();
        }
        this.coreHeight += 0.15D / s;
        this.torusWidth += 0.05D / s;
        this.rollerSize = this.torusWidth * 0.35D;
        this.convectionHeight = this.coreHeight + this.rollerSize;

        // Old heat used int division: (maxHeat * ticksExisted) / maxAge, so the colour steps.
        int maxHeat = (int) (50 * cs);
        this.heat = maxHeat - (maxHeat * this.tickCount) / maxAge;

        this.cloudlets.removeIf(cloudlet -> cloudlet.isDead);
    }

    /**
     * Old condensation block: a ring of small white puffs around the torus, one collar below the
     * cap and one above it. Positions are the old {@code rotateAroundZ(π/45·j)} followed by
     * {@code rotateAroundY(angle)}; the Y component of that vector was ignored by the old code.
     */
    private void spawnCondensation(boolean upper, double s, double cs, int budget,
                                   float quality) {
        int burst = Math.max(1, Math.round(CONDENSATION_BURST * quality));
        for (int i = 0; i < burst && this.cloudlets.size() < budget; i++) {
            for (int j = 0; j < CONDENSATION_LAYERS && this.cloudlets.size() < budget; j++) {
                float angle = (float) (Math.PI * 2.0D * this.random.nextDouble());
                double radius = this.torusWidth + this.rollerSize
                    * (upper ? 3.0D + this.random.nextDouble() * 0.5D
                             : 5.0D + this.random.nextDouble());
                double rx = radius * Math.cos(Math.PI / 45.0D * j);
                double px = getX() + rx * Math.cos(angle);
                double pz = getZ() - rx * Math.sin(angle);
                double py = upper
                    ? getY() + this.coreHeight + 25.0D + j * cs
                    : getY() + this.coreHeight - 5.0D + j * s;
                int life = (int) ((20 + this.tickCount / 10.0D)
                    * (1.0D + this.random.nextDouble() * 0.1D));
                Cloudlet cloud = new Cloudlet(px, py, pz, angle, life,
                    TorexType.CONDENSATION);
                cloud.setScale(0.125F * (float) cs, 3.0F * (float) cs);
                this.cloudlets.add(cloud);
            }
        }
    }

    /** Selftest hook: advances one client simulation step on the caller's thread. */
    public void debugTickClient() {
        tickClient();
    }

    public double getSimulationSpeed() {
        int lifetime = getMaxAge();
        int simSlow = lifetime / 4;
        int simStop = lifetime / 2;
        int life = this.tickCount;
        if (life > simStop) return 0.0D;
        if (life > simSlow) return 1.0D - ((double) (life - simSlow) / (double) (simStop - simSlow));
        return 1.0D;
    }

    public double getGreying() {
        int lifetime = getMaxAge();
        int greying = lifetime * 3 / 4;
        if (this.tickCount > greying) {
            return 1.0D + ((double) (this.tickCount - greying) / (double) (lifetime - greying));
        }
        return 1.0D;
    }

    public float getAlpha() {
        int lifetime = getMaxAge();
        int fadeOut = lifetime * 3 / 4;
        int life = this.tickCount;
        if (life > fadeOut) {
            float fac = (float) (life - fadeOut) / (float) (lifetime - fadeOut);
            return 1.0F - fac;
        }
        return 1.0F;
    }

    public int getMaxAge() {
        return (int) (45 * 20 * getScale());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public enum TorexType {
        STANDARD,
        SHOCK,
        RING,
        CONDENSATION
    }

    /** One billboard puff; the old inner class, kept non-static because it reads the entity state. */
    public final class Cloudlet {

        public double posX;
        public double posY;
        public double posZ;
        public double prevPosX;
        public double prevPosY;
        public double prevPosZ;
        public double motionX;
        public double motionY;
        public double motionZ;
        public int age;
        public final int cloudletLife;
        public final float angle;
        public boolean isDead;
        public final float rangeMod;
        public final float colorMod;
        // Scalar colour: the old Vec3 pair allocated one or two objects per puff per tick, which
        // at 32k puffs is ~640k allocations per second (the main source of GC hitching).
        public double colorR = 1.0D;
        public double colorG = 1.0D;
        public double colorB = 1.0D;
        public double prevColorR = 1.0D;
        public double prevColorG = 1.0D;
        public double prevColorB = 1.0D;
        public final TorexType type;

        private float startingScale = 1.0F;
        private float growingScale = 5.0F;
        private double motionMult = 1.0D;

        public Cloudlet(double posX, double posY, double posZ, float angle, int maxAge,
                        TorexType type) {
            this.posX = posX;
            this.posY = posY;
            this.posZ = posZ;
            this.angle = angle;
            this.cloudletLife = Math.max(1, maxAge);
            this.rangeMod = 0.3F + random.nextFloat() * 0.7F;
            this.colorMod = 0.8F + random.nextFloat() * 0.2F;
            this.type = type;
            updateColor();
        }

        public Cloudlet setScale(float start, float grow) {
            this.startingScale = start;
            this.growingScale = grow;
            return this;
        }

        public Cloudlet setMotion(double mult) {
            this.motionMult = mult;
            return this;
        }

        private void update() {
            this.age++;
            if (this.age > this.cloudletLife) {
                this.isDead = true;
            }
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;

            double ox = NukeTorexEntity.this.getX();
            double oz = NukeTorexEntity.this.getZ();
            double dx = ox - this.posX;
            double dz = oz - this.posZ;
            double simPosX = ox + Math.sqrt(dx * dx + dz * dz);
            double simPosZ = oz;

            switch (this.type) {
                case STANDARD -> {
                    computeConvection(simPosX, simPosZ);
                    double cx = this.motionX;
                    double cy = this.motionY;
                    double cz = this.motionZ;
                    computeLift(simPosX, simPosZ);
                    double factor = Mth.clamp(
                        (this.posY - NukeTorexEntity.this.getY()) / coreHeight, 0.0D, 1.0D);
                    this.motionX = cx * factor + this.motionX * (1.0D - factor);
                    this.motionY = cy * factor + this.motionY * (1.0D - factor);
                    this.motionZ = cz * factor + this.motionZ * (1.0D - factor);
                }
                case SHOCK -> {
                    double factor = Mth.clamp(
                        (this.posY - NukeTorexEntity.this.getY()) / coreHeight, 0.0D, 1.0D);
                    this.motionX = Math.cos(this.angle) * factor;
                    this.motionY = 0.0D;
                    this.motionZ = Math.sin(this.angle) * factor;
                }
                case RING -> computeRing(simPosX, simPosZ);
                case CONDENSATION -> {
                    double speed = 0.00002D * NukeTorexEntity.this.tickCount;
                    this.motionX = (this.posX - ox) * speed;
                    this.motionY = 0.0D;
                    this.motionZ = (this.posZ - oz) * speed;
                }
            }

            double mult = this.motionMult * getSimulationSpeed();
            this.posX += this.motionX * mult;
            this.posY += this.motionY * mult;
            this.posZ += this.motionZ * mult;
            updateColor();
        }

        /**
         * Old convection motion, scalar version. The old code allocated a Vec3 per step; with
         * ~32k puffs that is millions of objects per second. The maths (including the 1.7.10
         * {@code rotateAroundZ}, whose sign is the opposite of 1.20's {@code Vec3.zRot}) is kept.
         */
        private void computeConvection(double simPosX, double simPosZ) {
            double ox = NukeTorexEntity.this.getX();
            double oy = NukeTorexEntity.this.getY();
            double oz = NukeTorexEntity.this.getZ();
            double torusX = ox + torusWidth;
            double torusY = oy + coreHeight;
            double dx = torusX - simPosX;
            double dy = torusY - this.posY;
            double dz = oz - simPosZ;

            double roller = rollerSize * this.rangeMod;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz) / roller - 1.0D;
            double func = 1.0D - Math.exp(-dist);
            double rotAngle = func * Math.PI * 0.5D;

            double rx = -dx / dist;
            double ry = -dy / dist;
            double rz = -dz / dist;
            double cos = Math.cos(rotAngle);
            double sin = Math.sin(rotAngle);
            double rotX = rx * cos - ry * sin;
            double rotY = ry * cos + rx * sin;

            double mx = torusX + rotX - simPosX;
            double my = torusY + rotY - this.posY;
            double mz = rz;
            double len = Math.sqrt(mx * mx + my * my + mz * mz);
            if (len < 1.0E-4D) {
                this.motionX = 0.0D;
                this.motionY = 0.0D;
                this.motionZ = 0.0D;
                return;
            }

            double nx = mx / len;
            double ny = my / len;
            double nz = mz / len;
            double yCos = Math.cos(this.angle);
            double ySin = Math.sin(this.angle);
            this.motionX = nx * yCos + nz * ySin;
            this.motionY = ny;
            this.motionZ = nz * yCos - nx * ySin;
        }

        /** Old ring motion — same shape as convection, thinner roller and a higher torus centre. */
        private void computeRing(double simPosX, double simPosZ) {
            double ox = NukeTorexEntity.this.getX();
            double oy = NukeTorexEntity.this.getY();
            if (simPosX > ox + torusWidth * 2.0D) {
                this.motionX = 0.0D;
                this.motionY = 0.0D;
                this.motionZ = 0.0D;
                return;
            }

            double torusX = ox + torusWidth;
            double torusY = oy + coreHeight * 0.5D;
            double dx = torusX - simPosX;
            double dy = torusY - this.posY;
            double dz = NukeTorexEntity.this.getZ() - simPosZ;

            double roller = rollerSize * this.rangeMod * 0.25D;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz) / roller - 1.0D;
            double func = 1.0D - Math.exp(-dist);
            double rotAngle = func * Math.PI * 0.5D;

            double rx = -dx / dist;
            double ry = -dy / dist;
            double rz = -dz / dist;
            double cos = Math.cos(rotAngle);
            double sin = Math.sin(rotAngle);
            double rotX = rx * cos - ry * sin;
            double rotY = ry * cos + rx * sin;

            double mx = torusX + rotX - simPosX;
            double my = torusY + rotY - this.posY;
            double mz = rz;
            double len = Math.sqrt(mx * mx + my * my + mz * mz);
            if (len < 1.0E-4D) {
                this.motionX = 0.0D;
                this.motionY = 0.0D;
                this.motionZ = 0.0D;
                return;
            }

            double nx = mx / len;
            double ny = my / len;
            double nz = mz / len;
            double yCos = Math.cos(this.angle);
            double ySin = Math.sin(this.angle);
            this.motionX = nx * yCos + nz * ySin;
            this.motionY = ny;
            this.motionZ = nz * yCos - nx * ySin;
        }

        private void computeLift(double simPosX, double simPosZ) {
            double ox = NukeTorexEntity.this.getX();
            double oy = NukeTorexEntity.this.getY();
            double oz = NukeTorexEntity.this.getZ();
            double scale = Mth.clamp(
                1.0D - (simPosX - (ox + torusWidth)), 0.0D, 1.0D);

            double mx = ox - this.posX;
            double my = (oy + convectionHeight) - this.posY;
            double mz = oz - this.posZ;
            double len = Math.sqrt(mx * mx + my * my + mz * mz);
            if (len < 1.0E-4D) {
                this.motionX = 0.0D;
                this.motionY = 0.0D;
                this.motionZ = 0.0D;
                return;
            }
            this.motionX = mx / len * scale;
            this.motionY = my / len * scale;
            this.motionZ = mz / len * scale;
        }

        private void updateColor() {
            this.prevColorR = this.colorR;
            this.prevColorG = this.colorG;
            this.prevColorB = this.colorB;

            double exX = NukeTorexEntity.this.getX();
            double exY = NukeTorexEntity.this.getY() + coreHeight;
            double exZ = NukeTorexEntity.this.getZ();
            double distX = exX - this.posX;
            double distY = exY - this.posY;
            double distZ = exZ - this.posZ;
            double distSq = (distX * distX + distY * distY + distZ * distZ) / heat;
            double dist = Math.max(Math.sqrt(distSq), 1.0D);
            double col = 2.0D / dist;

            int type = getTorexType();
            if (type == 1) {
                this.colorR = Math.max(col, 0.25D);
                this.colorG = Math.max(col * 2.0D, 0.25D);
                this.colorB = Math.max(col * 0.5D, 0.25D);
            } else if (type == 2) {
                // Old Bale: the ring stays monochrome, the puffs get an HSB hue from the angle.
                if (this.type == TorexType.RING) {
                    this.colorR = Math.max(col, 0.25D);
                    this.colorG = this.colorR;
                    this.colorB = this.colorR;
                } else {
                    int rgb = Mth.hsvToRgb(this.angle / (float) (Math.PI * 2.0D), 1.0F, 1.0F);
                    this.colorR = ((rgb >> 16) & 255) / 255.0D;
                    this.colorG = ((rgb >> 8) & 255) / 255.0D;
                    this.colorB = (rgb & 255) / 255.0D;
                }
            } else {
                this.colorR = Math.max(col * 2.0D, 0.25D);
                this.colorG = Math.max(col * 1.5D, 0.25D);
                this.colorB = Math.max(col * 0.5D, 0.25D);
            }
        }

        /** Entity-relative interpolated position; fills a reusable (x, y, z) scratch array. */
        public void getInterpPos(float interp, float[] out) {
            double ox = NukeTorexEntity.this.getX();
            double oy = NukeTorexEntity.this.getY();
            double oz = NukeTorexEntity.this.getZ();
            double x = this.prevPosX + (this.posX - this.prevPosX) * interp;
            double y = this.prevPosY + (this.posY - this.prevPosY) * interp;
            double z = this.prevPosZ + (this.posZ - this.prevPosZ) * interp;
            if (this.type != TorexType.SHOCK) {
                float scale = getScale();
                x = (x - ox) * scale + ox;
                y = (y - oy) * scale + oy;
                z = (z - oz) * scale + oz;
            }
            out[0] = (float) (x - ox);
            out[1] = (float) (y - oy);
            out[2] = (float) (z - oz);
        }

        /** Interpolated RGB, greying applied; fills a reusable (r, g, b) scratch array. */
        public void getInterpColor(float interp, float[] out) {
            if (this.type == TorexType.CONDENSATION) {
                out[0] = 1.0F;
                out[1] = 1.0F;
                out[2] = 1.0F;
                return;
            }
            double greying = getGreying();
            if (this.type == TorexType.RING) greying += 1.0D;
            out[0] = (float) ((this.prevColorR
                + (this.colorR - this.prevColorR) * interp) * greying);
            out[1] = (float) ((this.prevColorG
                + (this.colorG - this.prevColorG) * interp) * greying);
            out[2] = (float) ((this.prevColorB
                + (this.colorB - this.prevColorB) * interp) * greying);
        }

        public float getAlpha() {
            // Must be the entity's fade-out curve, not this method (unqualified calls resolve to
            // the inner class first and turned this into infinite recursion).
            float alpha = (1.0F - ((float) this.age / (float) this.cloudletLife))
                * NukeTorexEntity.this.getAlpha();
            if (this.type == TorexType.CONDENSATION) alpha *= 0.25F;
            return alpha;
        }

        public float getScale() {
            float base = this.startingScale + ((float) this.age / (float) this.cloudletLife)
                * this.growingScale;
            if (this.type != TorexType.SHOCK) base *= NukeTorexEntity.this.getScale();
            return base;
        }
    }
}
