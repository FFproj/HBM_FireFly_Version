package org.ffp.hbm1201machine.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.client.render.RbmkStaticMeshes;
import org.ffp.hbm1201machine.common.config.RbmkClientConfig;

/**
 * Per-frame counters for the RBMK BER, shown on the F3 overlay. Useful when a player reports
 * "look at the reactor and it stutters": the numbers separate "the renderer is drawing a lot"
 * from "the renderer is cheap, look elsewhere".
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class RbmkClientStats {

    private static int visible;
    private static int rendered;
    private static int lastVisible;
    private static int lastRendered;

    private RbmkClientStats() {}

    public static void countVisible() { visible++; }
    public static void countRendered() { rendered++; }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        lastVisible = visible;
        lastRendered = rendered;
        visible = 0;
        rendered = 0;
        RbmkStaticMeshes.endFrame();
    }

    /**
     * Bake the GPU-resident meshes from the tick, never from a render pass: opening a
     * {@code BufferBuilder} while a {@code MultiBufferSource} batch is live was the cause of the
     * "place a console, lose frames until a GUI opens" report (CMD-2026-11-26-729).
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        RbmkStaticMeshes.tick();
    }

    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        event.getLeft().add("[RBMK] visible=" + lastVisible + " rendered=" + lastRendered
            + " rodLod=" + RbmkClientConfig.ROD_LOD.get()
            + " view=" + RbmkClientConfig.COLUMN_VIEW.get()
            + " cherenkov=" + RbmkClientConfig.CHERENKOV.get()
            + " console=0x" + Integer.toHexString(RbmkConsoleDebug.mask())
            + " mesh=" + RbmkStaticMeshes.status()
            + " meshFrame=" + RbmkStaticMeshes.lastFrameDraws()
            + "/fall=" + RbmkStaticMeshes.lastFrameFallbacks());
    }
}
