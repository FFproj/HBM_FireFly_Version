package org.ffp.hbm1201nuclear.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;

/**
 * Old {@code ModEventHandlerClient} NUKE FLASH: a full-screen white overlay that lasts 5 seconds
 * after a Torex cloud's first ticks. The old renderer refreshed the timestamp at most once per
 * second while {@code ticksExisted < 10}; the decay is {@code (timestamp + 5000 - now) / 5000}.
 *
 * <p>Vanilla's GUI fill uses alpha blending instead of the old additive blend; the visual result
 * is still a white flash, slightly less blown out at low alpha.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, value = Dist.CLIENT)
public final class NukeFlashOverlay {

    private static final int DURATION_MS = 5_000;

    private static long flashTimestamp;
    private static int flashColor = 0xFFFFFF;
    private static int flashDuration = DURATION_MS;
    private static float flashStrength = 1.0F;

    /** Called by {@code NukeTorexRenderer} while the cloud is younger than 10 ticks. */
    public static void trigger() {
        trigger(0xFFFFFF, DURATION_MS, 1.0F);
    }

    /**
     * Tinted flash used by The Blue Rinse: cyan, short, and weaker than the Torex whiteout.
     *
     * @param rgb        0xRRGGBB
     * @param durationMs how long the flash lasts
     * @param strength   0..1 multiplier on the alpha ramp
     */
    public static void trigger(int rgb, int durationMs, float strength) {
        flashColor = rgb & 0xFFFFFF;
        flashDuration = Math.max(1, durationMs);
        flashStrength = Mth.clamp(strength, 0.0F, 1.0F);
        long now = System.currentTimeMillis();
        if (now - flashTimestamp > 1_000L) {
            flashTimestamp = now;
        }
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!NuclearConfig.hudFlash) return;
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) return;

        long remaining = flashTimestamp + flashDuration - System.currentTimeMillis();
        if (remaining <= 0L) return;

        int alpha = (int) (remaining / (float) flashDuration * 255.0F * flashStrength);
        if (alpha <= 0) return;

        GuiGraphics graphics = event.getGuiGraphics();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        graphics.fill(0, 0, width, height, (alpha << 24) | flashColor);
    }

    private NukeFlashOverlay() {}
}
