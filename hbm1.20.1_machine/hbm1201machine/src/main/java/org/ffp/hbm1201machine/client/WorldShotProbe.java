package org.ffp.hbm1201machine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.ffp.hbm1201machine.Hbm1201machine;

import java.io.File;

/**
 * Dev-only world screenshot probe. When a {@code world-shot.flag} file exists in the run directory,
 * waits for the quick-play world to settle, grabs one {@link Screenshot} from the main render
 * target and logs {@code [hbm-world-shot] done}. Used by headless visual smoke scripts so
 * screenshots never depend on desktop focus.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class WorldShotProbe {

    private static boolean initialized;
    private static boolean active;
    private static int ticks;
    private static boolean grabbed;

    private WorldShotProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!initialized) {
            initialized = true;
            active = !FMLEnvironment.production && new File("world-shot.flag").isFile();
        }
        if (!active || mc.player == null || mc.level == null || mc.screen != null) return;
        if (ticks++ < 160) return;
        if (!grabbed) {
            grabbed = true;
            try {
                Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> { });
                Hbm1201machine.LOGGER.info("[hbm-world-shot] done");
            } catch (Throwable t) {
                Hbm1201machine.LOGGER.warn("[hbm-world-shot] failed: {}", t.toString());
            }
            active = false;
        }
    }
}
