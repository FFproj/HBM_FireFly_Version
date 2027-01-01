package com.fireflytech.core.api.explosion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Everything the engine needs to know about one detonation, replacing the old
 * {@code explode(power, radiation)} pair.
 *
 * <p>Build one through {@link #builder(ExplosionType)}; the builder seeds the type's defaults so
 * callers only override what they care about:</p>
 *
 * <pre>{@code
 * ExplosionEngine.detonate(level, pos, ExplosionSpec.builder(ExplosionType.NUKE)
 *     .radius(35).radiation(1500).build());
 * }</pre>
 *
 * @param type          blast family, see {@link ExplosionType}
 * @param radius        destruction radius in blocks (also the vanilla blast power used for it)
 * @param rayStrength   crater irregularity: 0 = perfect sphere, 1 = very jagged rays
 * @param crater        whether blocks are destroyed
 * @param fire          whether the blast ignites blocks
 * @param radiation     contamination deposited over the radius (µSv at the centre)
 * @param entityDamage  extra direct damage multiplier on top of the vanilla blast (0 = none)
 * @param spawnCloud    whether callbacks should spawn the mushroom/cloud effect
 * @param sound         optional detonation sound played at the centre
 * @param shape         terrain job id ({@link ExplosionShapes}); null = the type's default
 * @param craterDepth   column/shaft depth in blocks; 0 = derive from the radius
 * @param falloutField  whether the blast writes the chunk radiation field
 * @param falloutRain   whether the fallout-rain aftermath runs
 */
public record ExplosionSpec(ExplosionType type,
                            float radius,
                            float rayStrength,
                            boolean crater,
                            boolean fire,
                            float radiation,
                            double entityDamage,
                            boolean spawnCloud,
                            @Nullable ResourceLocation sound,
                            @Nullable ResourceLocation shape,
                            float craterDepth,
                            boolean falloutField,
                            boolean falloutRain) {

    public ExplosionSpec {
        if (type == null) throw new IllegalArgumentException("explosion type must not be null");
        if (radius < 0.0F) radius = 0.0F;
        if (rayStrength < 0.0F) rayStrength = 0.0F;
        if (rayStrength > 1.0F) rayStrength = 1.0F;
        if (radiation < 0.0F) radiation = 0.0F;
        if (entityDamage < 0.0D) entityDamage = 0.0D;
        if (craterDepth < 0.0F) craterDepth = 0.0F;
    }

    public static Builder builder(ExplosionType type) {
        return new Builder(type);
    }

    public static Builder builder() {
        return new Builder(ExplosionType.STANDARD);
    }

    // ------------------------------------------------------------------ persistence

    /** Serialises every field; {@link #load(CompoundTag)} accepts tags from older builds. */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("type", type.name());
        tag.putFloat("radius", radius);
        tag.putFloat("rayStrength", rayStrength);
        tag.putBoolean("crater", crater);
        tag.putBoolean("fire", fire);
        tag.putFloat("radiation", radiation);
        tag.putDouble("entityDamage", entityDamage);
        tag.putBoolean("spawnCloud", spawnCloud);
        if (sound != null) tag.putString("sound", sound.toString());
        if (shape != null) tag.putString("shape", shape.toString());
        tag.putFloat("craterDepth", craterDepth);
        tag.putBoolean("falloutField", falloutField);
        tag.putBoolean("falloutRain", falloutRain);
        return tag;
    }

    public static ExplosionSpec load(CompoundTag tag) {
        ExplosionType type = explosionType(tag.getString("type"));
        Builder builder = builder(type)
            .radius(tag.getFloat("radius"))
            .rayStrength(tag.getFloat("rayStrength"))
            .crater(tag.getBoolean("crater"))
            .fire(tag.getBoolean("fire"))
            .radiation(tag.getFloat("radiation"))
            .entityDamage(tag.getDouble("entityDamage"))
            .spawnCloud(tag.getBoolean("spawnCloud"))
            .craterDepth(tag.getFloat("craterDepth"));
        if (tag.contains("sound")) {
            ResourceLocation sound = ResourceLocation.tryParse(tag.getString("sound"));
            if (sound != null) builder.sound(sound);
        }
        if (tag.contains("shape")) {
            ResourceLocation shape = ResourceLocation.tryParse(tag.getString("shape"));
            if (shape != null) builder.shape(shape);
        }
        if (tag.contains("falloutField")) builder.falloutField(tag.getBoolean("falloutField"));
        if (tag.contains("falloutRain")) builder.falloutRain(tag.getBoolean("falloutRain"));
        return builder.build();
    }

    private static ExplosionType explosionType(String name) {
        for (ExplosionType type : ExplosionType.values()) {
            if (type.name().equals(name)) return type;
        }
        return ExplosionType.NUKE;
    }

    /** Type-specific defaults; every setter is a plain override. */
    public static final class Builder {

        private final ExplosionType type;
        private float radius;
        private float rayStrength;
        private boolean crater;
        private boolean fire;
        private float radiation;
        private double entityDamage;
        private boolean spawnCloud;
        private ResourceLocation sound;
        private ResourceLocation shape;
        private float craterDepth;
        /** Null = derive from the final radiation value. */
        private Boolean falloutField;
        private Boolean falloutRain;

        private Builder(ExplosionType type) {
            this.type = type;
            switch (type) {
                case MINI_NUKE -> {
                    radius = 12.0F;
                    rayStrength = 0.4F;
                    crater = true;
                    fire = true;
                    radiation = 400.0F;
                    entityDamage = 1.0D;
                    spawnCloud = true;
                }
                case NUKE -> {
                    radius = 35.0F;
                    rayStrength = 0.5F;
                    crater = true;
                    fire = true;
                    radiation = 1500.0F;
                    entityDamage = 2.0D;
                    spawnCloud = true;
                }
                case BALEFIRE -> {
                    radius = 30.0F;
                    rayStrength = 0.6F;
                    crater = true;
                    fire = true;
                    radiation = 0.0F;
                    entityDamage = 2.0D;
                    spawnCloud = true;
                }
                case CHAOS -> {
                    radius = 20.0F;
                    rayStrength = 0.9F;
                    crater = true;
                    fire = false;
                    radiation = 0.0F;
                    entityDamage = 1.0D;
                    spawnCloud = false;
                }
                default -> {
                    radius = 4.0F;
                    rayStrength = 0.3F;
                    crater = true;
                    fire = false;
                    radiation = 0.0F;
                    entityDamage = 0.0D;
                    spawnCloud = false;
                }
            }
        }

        public Builder radius(float radius) {
            this.radius = radius;
            return this;
        }

        public Builder rayStrength(float rayStrength) {
            this.rayStrength = rayStrength;
            return this;
        }

        public Builder crater(boolean crater) {
            this.crater = crater;
            return this;
        }

        public Builder fire(boolean fire) {
            this.fire = fire;
            return this;
        }

        public Builder radiation(float radiation) {
            this.radiation = radiation;
            return this;
        }

        public Builder entityDamage(double entityDamage) {
            this.entityDamage = entityDamage;
            return this;
        }

        public Builder spawnCloud(boolean spawnCloud) {
            this.spawnCloud = spawnCloud;
            return this;
        }

        public Builder sound(@Nullable ResourceLocation sound) {
            this.sound = sound;
            return this;
        }

        /** Terrain job id; null keeps the type's default. */
        public Builder shape(@Nullable ResourceLocation shape) {
            this.shape = shape;
            return this;
        }

        /** Column/shaft depth in blocks; 0 derives it from the radius. */
        public Builder craterDepth(float craterDepth) {
            this.craterDepth = craterDepth;
            return this;
        }

        /** Whether the chunk radiation field is written; omitted = derived from radiation. */
        public Builder falloutField(boolean falloutField) {
            this.falloutField = falloutField;
            return this;
        }

        /** Whether the fallout-rain aftermath runs; omitted = derived from radiation. */
        public Builder falloutRain(boolean falloutRain) {
            this.falloutRain = falloutRain;
            return this;
        }

        public ExplosionSpec build() {
            boolean field = falloutField != null ? falloutField : radiation > 0.0F;
            boolean rain = falloutRain != null ? falloutRain : radiation > 0.0F;
            return new ExplosionSpec(type, radius, rayStrength, crater, fire, radiation,
                entityDamage, spawnCloud, sound, shape, craterDepth, field, rain);
        }
    }
}
