package org.ffp.hbm1201nuclear.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.world.FalloutBiomes;

/**
 * Old {@code ModEventHandlerRenderer.getBiomeFogColors}: in a crater biome the fog colour was the
 * biome's sky colour multiplied by the celestial sky brightness, so the fog darkened at night.
 *
 * <p>1.20's biome {@code effects.fog_color} already supplies the colour (we set it to the old sky
 * colour); this hook only adds the day/night modulation. The old code averaged the biome blend
 * range around the player; the camera biome is enough here because the crater biomes cover the
 * whole fallout area.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CraterFogEvents {

    private CraterFogEvents() {}

    @SubscribeEvent
    public static void computeFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) return;

        BlockPos pos = event.getCamera().getBlockPosition();
        ResourceKey<Biome> key = level.getBiome(pos).unwrapKey().orElse(null);
        if (key != FalloutBiomes.CRATER && key != FalloutBiomes.CRATER_INNER
            && key != FalloutBiomes.CRATER_OUTER
            && key != FalloutBiomes.CRATER_WINTER && key != FalloutBiomes.CRATER_WINTER_INNER
            && key != FalloutBiomes.CRATER_WINTER_OUTER) {
            return;
        }

        // Old formula: cos(celestialAngle * 2pi) * 2 + 0.5, clamped; 0 at midnight, 1 at noon.
        float angle = level.getTimeOfDay((float) event.getPartialTick());
        float brightness = Mth.clamp(Mth.cos(angle * (float) Math.PI * 2.0F) * 2.0F + 0.5F,
            0.0F, 1.0F);
        event.setRed(event.getRed() * brightness);
        event.setGreen(event.getGreen() * brightness);
        event.setBlue(event.getBlue() * brightness);
    }
}
