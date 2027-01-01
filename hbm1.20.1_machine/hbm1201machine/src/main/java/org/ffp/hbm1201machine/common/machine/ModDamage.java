package org.ffp.hbm1201machine.common.machine;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * 1.20 data-driven equivalents of the old {@code ModDamageSource} entries used by the radio
 * batch. The old sources were {@code setDamageIsAbsolute().setDamageBypassesArmor()}; the port
 * declares the two types under {@code data/hbm1201machine/damage_type/} and adds them to the
 * {@code minecraft:bypasses_armor / bypasses_effects / bypasses_enchantments} tags.
 */
public final class ModDamage {

    public static final ResourceKey<DamageType> ENERVATION = key("enervation");
    public static final ResourceKey<DamageType> BROADCAST = key("broadcast");
    public static final ResourceKey<DamageType> TAINT = key("taint");

    private ModDamage() {}

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(Hbm1201machine.MODID, name));
    }

    /** Applies an absolute-style hit; server side only (the registry lives on the server). */
    public static void hurt(Entity target, ResourceKey<DamageType> type, float amount) {
        if (!(target.level() instanceof ServerLevel level)) return;
        DamageSource source = new DamageSource(
            level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
        target.hurt(source, amount);
    }
}
