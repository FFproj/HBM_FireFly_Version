package org.ffp.hbm1201nuclear.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.entity.NukeTorexEntity;

/**
 * Ties the mushroom cloud's puff density to the vanilla particle setting.
 *
 * <p>The old 1.7.10 Torex ignored {@code gameSettings.particleSetting}, so a 32k-billboard cloud
 * had no player-facing cost control. This maps All/Decreased/Minimal to 100/50/25% of the spawn
 * counts and the cloudlet budget; it runs only on the client, where the cloud is simulated.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, value = Dist.CLIENT)
public final class NukeTorexQuality {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        // Old Torex ignored the particle setting; only scale when the adaptation is enabled.
        if (!NuclearConfig.particleQuality) {
            NukeTorexEntity.clientQuality = 1.0F;
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options == null) return;

        NukeTorexEntity.clientQuality = switch (minecraft.options.particles().get()) {
            case DECREASED -> 0.5F;
            case MINIMAL -> 0.25F;
            default -> 1.0F;
        };
    }

    private NukeTorexQuality() {}
}
