package org.ffp.hbm1201nuclear.client.radiation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.common.init.ModSounds;

/**
 * Radiation HUD: a dose bar in the lower-left corner plus a geiger click whose rate follows the
 * ambient field. The old mod drew the same information through its own HUD/geiger item; the port
 * keeps it always-on so the player can see the price of standing next to fallout.
 *
 * <p>Data comes from {@link RadiationClientData}, pushed once per second by the server; the
 * client never simulates radiation.</p>
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RadiationOverlayRenderer {

    /** Dose that fills the bar; the sickness stage 5 threshold. */
    private static final float BAR_MAX = 1000.0F;
    private static final int BAR_WIDTH = 100;
    private static final int BAR_HEIGHT = 7;

    private static int geigerTimer;

    private RadiationOverlayRenderer() {}

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        float dose = RadiationClientData.dose();
        float ambient = RadiationClientData.ambient();
        if (dose < 0.05F && ambient < 0.05F) return;

        GuiGraphics graphics = event.getGuiGraphics();
        int x = 10;
        int y = mc.getWindow().getGuiScaledHeight() - 52;
        int color = colorFor(dose);

        graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, 0x90000000);
        int filled = (int) (Math.min(dose / BAR_MAX, 1.0F) * BAR_WIDTH);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + BAR_HEIGHT, color);
        }

        graphics.drawString(mc.font,
            Component.translatable("hud.hbm1201nuclear.radiation", String.format("%.1f", dose)),
            x, y - 10, color, true);

        if (ambient >= 0.05F) {
            graphics.drawString(mc.font,
                Component.translatable("hud.hbm1201nuclear.ambient",
                    String.format("%.1f", ambient), Math.round(RadiationClientData.protection())),
                x + BAR_WIDTH + 4, y, 0xFFAAAAAA, true);
        }
    }

    /** Bar colour follows the old stage colours (green < 200 ... dark grey at 1000+). */
    private static int colorFor(float dose) {
        if (dose >= 1000.0F) return 0xFF555555;
        if (dose >= 800.0F) return 0xFFAA0000;
        if (dose >= 600.0F) return 0xFFFF5555;
        if (dose >= 400.0F) return 0xFFFFAA00;
        if (dose >= 200.0F) return 0xFFFFFF55;
        return 0xFF55FF55;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) {
            geigerTimer = 0;
            return;
        }

        float ambient = RadiationClientData.ambient();
        if (ambient < 0.05F) {
            geigerTimer = 0;
            return;
        }
        if (--geigerTimer > 0) return;

        // More radiation, faster clicking: ~2 ticks apart at high fields, ~2s at trace levels.
        geigerTimer = Math.max(2, (int) (40.0F / (1.0F + ambient * 0.25F)));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.GEIGER.get(), 1.0F));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RadiationClientData.reset();
    }
}
