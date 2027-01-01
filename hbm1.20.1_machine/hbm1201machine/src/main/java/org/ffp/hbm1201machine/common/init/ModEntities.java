package org.ffp.hbm1201machine.common.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.entity.MeteorEntity;
import org.ffp.hbm1201machine.common.entity.DigammaSpearEntity;
import org.ffp.hbm1201machine.common.entity.EntityMinerRocket;
import org.ffp.hbm1201machine.common.entity.EntityMovingItem;
import org.ffp.hbm1201machine.common.entity.EntityRbmkDebris;
import org.ffp.hbm1201machine.common.entity.EntitySoyuz;
import org.ffp.hbm1201machine.common.entity.EntitySoyuzCapsule;
import org.ffp.hbm1201machine.common.entity.EntityTurretRocket;
import org.ffp.hbm1201machine.common.entity.EntityTurretShell;
import org.ffp.hbm1201nuclear.common.entity.EntityZirnoxDebris;

/** Entity registry for the machine module. */
public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Hbm1201machine.MODID);

    /** Old {@code EntityMissileCustom}: the assembled missile flown from a launcher. */
    public static final RegistryObject<EntityType<
        org.ffp.hbm1201machine.common.entity.EntityMissileCustom>> MISSILE_CUSTOM =
        ENTITIES.register("missile_custom", () -> EntityType.Builder
            .<org.ffp.hbm1201machine.common.entity.EntityMissileCustom>of(
                org.ffp.hbm1201machine.common.entity.EntityMissileCustom::new, MobCategory.MISC)
            .sized(1.5F, 1.5F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .build(new ResourceLocation(Hbm1201machine.MODID, "missile_custom").toString()));

    /** M2b-3: one generic entity for the 28 pre-assembled missiles. */
    public static final RegistryObject<EntityType<
        org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt>> MISSILE_PREBUILT =
        ENTITIES.register("missile_prebuilt", () -> EntityType.Builder
            .<org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt>of(
                org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt::new,
                MobCategory.MISC)
            .sized(1.0F, 1.0F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .build(new ResourceLocation(Hbm1201machine.MODID, "missile_prebuilt").toString()));

    /** Richard turret rocket (old {@code EntityBulletBaseMK4} with a rocket config). */
    public static final RegistryObject<EntityType<EntityTurretRocket>> TURRET_ROCKET =
        ENTITIES.register("turret_rocket", () -> EntityType.Builder
            .<EntityTurretRocket>of(EntityTurretRocket::new, MobCategory.MISC)
            .sized(0.3F, 0.3F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .build(new ResourceLocation(Hbm1201machine.MODID, "turret_rocket").toString()));

    /** Jeremy 240mm shell (old {@code EntityBulletBaseMK4} with a shell config). */
    public static final RegistryObject<EntityType<EntityTurretShell>> TURRET_SHELL =
        ENTITIES.register("turret_shell", () -> EntityType.Builder
            .<EntityTurretShell>of(EntityTurretShell::new, MobCategory.MISC)
            .sized(0.4F, 0.4F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .build(new ResourceLocation(Hbm1201machine.MODID, "turret_shell").toString()));

    /** HIMARS guided artillery rocket (old {@code EntityArtilleryRocket}). */
    public static final RegistryObject<EntityType<
        org.ffp.hbm1201machine.common.entity.EntityArtilleryRocket>> ARTILLERY_ROCKET =
        ENTITIES.register("artillery_rocket", () -> EntityType.Builder
            .<org.ffp.hbm1201machine.common.entity.EntityArtilleryRocket>of(
                org.ffp.hbm1201machine.common.entity.EntityArtilleryRocket::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(16)
            .updateInterval(1)
            .build(new ResourceLocation(Hbm1201machine.MODID, "artillery_rocket").toString()));

    /** Old {@code EntityMinerRocket}: 1x3 cargo lander driven by the sat dock. */
    public static final RegistryObject<EntityType<EntityMinerRocket>> MINER_ROCKET =
        ENTITIES.register("miner_rocket", () -> EntityType.Builder
            .<EntityMinerRocket>of(EntityMinerRocket::new, MobCategory.MISC)
            .sized(1.0F, 3.0F)
            .clientTrackingRange(8)
            .updateInterval(2)
            .build(new ResourceLocation(Hbm1201machine.MODID, "miner_rocket").toString()));

    /** Old {@code EntitySoyuz}: the 5x50 launch vehicle. */
    public static final RegistryObject<EntityType<EntitySoyuz>> SOYUZ =
        ENTITIES.register("soyuz", () -> EntityType.Builder
            .<EntitySoyuz>of(EntitySoyuz::new, MobCategory.MISC)
            .sized(5.0F, 50.0F)
            .clientTrackingRange(16)
            .updateInterval(2)
            .build(new ResourceLocation(Hbm1201machine.MODID, "soyuz").toString()));

    /** Old {@code EntitySoyuzCapsule}: the cargo return capsule. */
    public static final RegistryObject<EntityType<EntitySoyuzCapsule>> SOYUZ_CAPSULE =
        ENTITIES.register("soyuz_capsule_entity", () -> EntityType.Builder
            .<EntitySoyuzCapsule>of(EntitySoyuzCapsule::new, MobCategory.MISC)
            .sized(2.0F, 2.0F)
            .clientTrackingRange(16)
            .updateInterval(2)
            .build(new ResourceLocation(Hbm1201machine.MODID, "soyuz_capsule_entity").toString()));

    /** Old {@code EntityMovingItem}: an item stack riding a conveyor. */
    public static final RegistryObject<EntityType<EntityMovingItem>> MOVING_ITEM =
        ENTITIES.register("moving_item", () -> EntityType.Builder
            .<EntityMovingItem>of(EntityMovingItem::new, MobCategory.MISC)
            .sized(0.375F, 0.375F)
            .clientTrackingRange(8)
            .updateInterval(2)
            .build(new ResourceLocation(Hbm1201machine.MODID, "moving_item").toString()));

    /** Old {@code EntityZirnoxDebris}: the six meltdown wreckage pieces. */
    public static final RegistryObject<EntityType<EntityZirnoxDebris>> ZIRNOX_DEBRIS =
        ENTITIES.register("zirnox_debris", () -> EntityType.Builder
            .<EntityZirnoxDebris>of(EntityZirnoxDebris::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(10)
            .updateInterval(2)
            .build(new ResourceLocation(Hbm1201machine.MODID, "zirnox_debris").toString()));

    /** Old {@code EntityRBMKDebris}: the six RBMK meltdown wreckage pieces. */
    public static final RegistryObject<EntityType<EntityRbmkDebris>> RBMK_DEBRIS =
        ENTITIES.register("rbmk_debris", () -> EntityType.Builder
            .<EntityRbmkDebris>of(EntityRbmkDebris::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(10)
            .updateInterval(2)
            .build(new ResourceLocation(Hbm1201machine.MODID, "rbmk_debris").toString()));

    /** Old {@code EntitySpear}: the digamma lance dropped over a DRX meltdown. */
    public static final RegistryObject<EntityType<DigammaSpearEntity>> DIGAMMA_SPEAR =
        ENTITIES.register("digamma_spear", () -> EntityType.Builder
            .<DigammaSpearEntity>of(DigammaSpearEntity::new, MobCategory.MISC)
            .sized(2.0F, 10.0F)
            .clientTrackingRange(32)
            .updateInterval(10)
            .build(new ResourceLocation(Hbm1201machine.MODID, "digamma_spear").toString()));

    /** Old {@code EntityMeteor}: falls from the sky and leaves a meteorite crater. */
    public static final RegistryObject<EntityType<MeteorEntity>> METEOR =
        ENTITIES.register("meteor", () -> EntityType.Builder
            .<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
            .sized(4.0F, 4.0F)
            .clientTrackingRange(128)
            .updateInterval(1)
            .build(new ResourceLocation(Hbm1201machine.MODID, "meteor").toString()));

    private ModEntities() {
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
