package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.hazard.HazmatRegistry;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.radiation.RadiationSystem;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.entity.NuclearCreeper;
import org.ffp.hbm1201nuclear.common.entity.NukeCloudMk4Entity;
import org.ffp.hbm1201nuclear.common.entity.NukeMukeEntity;
import org.ffp.hbm1201nuclear.common.entity.NukeTorexEntity;
import org.ffp.hbm1201nuclear.common.explosion.NuclearBlastMaterials;
import org.ffp.hbm1201nuclear.common.explosion.NuclearExplosionAftermath;
import org.ffp.hbm1201nuclear.common.hazard.ModHazards;
import org.ffp.hbm1201nuclear.common.hazard.NuclearHazardSink;
import org.ffp.hbm1201nuclear.common.init.ModEffects;
import org.ffp.hbm1201nuclear.common.item.RadXItem;
import org.ffp.hbm1201nuclear.common.radiation.NuclearRadiationEffects;

/** Loading-time (MOD bus) setup for the nuclear module, kept out of the @Mod main class. */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CommonSetupEvents {

    private CommonSetupEvents() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        // The radiation engine is now core-owned; only content hooks are registered here.
        RadiationSystem.registerImmunity(entity -> entity instanceof NuclearCreeper);
        RadiationSystem.registerEffect(NuclearRadiationEffects.INSTANCE);

        // The explosion engine itself is core-owned now; only blocks and aftermath are content.
        ExplosionEngine.installMaterials(NuclearBlastMaterials.INSTANCE);
        ExplosionEngine.addAftermath(NuclearExplosionAftermath.INSTANCE);

        // Hazard table + effect handler (core API, content data).
        NuclearHazardSink.install();
        ModHazards.register();

        // Attachment masks (B2d-2): a helmet's helmet_only gas-mask mod supplies its filter and
        // blacklist to the core protection query (old ArmorUtil recursive filter lookup).
        com.fireflytech.core.api.hazard.ProtectionRegistry.installFilterProvider(
            new com.fireflytech.core.api.hazard.ProtectionRegistry.FilterProvider() {
                @Override
                public net.minecraft.world.item.ItemStack filter(
                    net.minecraft.world.item.ItemStack helmet,
                    @org.jetbrains.annotations.Nullable
                    net.minecraft.world.entity.LivingEntity entity) {
                    net.minecraft.world.item.ItemStack mod =
                        org.ffp.hbm1201nuclear.common.item.mods.GasMaskAttachmentModItem
                            .attachmentStackOf(helmet);
                    if (mod.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
                    return ((org.ffp.hbm1201nuclear.common.item.mods
                        .GasMaskAttachmentModItem) mod.getItem()).filter(mod);
                }

                @Override
                public java.util.Set<com.fireflytech.core.api.hazard.ProtectionClass>
                        blacklist(net.minecraft.world.item.ItemStack helmet,
                                  @org.jetbrains.annotations.Nullable
                                  net.minecraft.world.entity.LivingEntity entity) {
                    var attachment = org.ffp.hbm1201nuclear.common.item.mods
                        .GasMaskAttachmentModItem.attachmentOf(helmet);
                    return attachment == null ? java.util.Collections.emptySet()
                        : attachment.blacklist();
                }
            });

        // Heavy-metal pollution needs a content potion; core applies it at the old thresholds.
        PollutionSystem.installLeadEffect(() -> ModEffects.LEAD.get());
        // Ecology succession: content-side PollutionEffect, no core changes.
        PollutionSystem.registerEffect(
            org.ffp.hbm1201nuclear.common.ecology.EcologySuccessionEffect.INSTANCE);

        // Old HazmatRegistry: +0.2 resistance while the radx effect is active.
        HazmatRegistry.installBonusProvider(entity ->
            entity instanceof Player player && player.hasEffect(ModEffects.RADX.get())
                ? RadXItem.RESISTANCE : 0.0D);

        // Old ArmorFSB.setRadResist / setHazardClass for the powered suits (batch B2a).
        org.ffp.hbm1201nuclear.common.init.ModItems.registerPoweredArmor();
        // Batch B2b-1: taurun / trenchmaster / steam suit.
        org.ffp.hbm1201nuclear.common.init.ModItems.registerB2b1Armor();
        // Batch B2b-2: BJ jetpack suit (bismuth has no radiation resistance).
        org.ffp.hbm1201nuclear.common.init.ModItems.registerB2b2Armor();

        // Every blast whose spec asks for a cloud spawns one; the simulation runs client-side, so
        // the server only owns the entity lifetime. MUKE is the old small-nuke particle cloud
        // (cheap); TOREX is the full billboard cloud (old look, tens of thousands of quads);
        // MK4 is the community edition's model mushroom.
        ExplosionEngine.addCallback((level, x, y, z, spec) -> {
            if (!spec.spawnCloud()) return;
            if (NuclearConfig.cloudStyle == NuclearConfig.CloudStyle.TOREX) {
                NukeTorexEntity.spawn(level, x, y, z, spec.radius());
            } else if (NuclearConfig.cloudStyle == NuclearConfig.CloudStyle.MK4) {
                NukeCloudMk4Entity.spawn(level, x, y, z, spec.radius(), 0);
            } else {
                NukeMukeEntity.spawn(level, x, y, z, spec.radius());
            }
        });
    }
}
