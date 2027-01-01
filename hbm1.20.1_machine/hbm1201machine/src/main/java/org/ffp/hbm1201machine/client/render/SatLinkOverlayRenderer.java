package org.ffp.hbm1201machine.client.render;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.SatLinkBehavior;

/**
 * Old {@code MachineSatLink.printHook} / {@code ILookOverlay}: while the crosshair points at a
 * satellite ground station, show the station title, frequency, connection state and whatever the
 * linked satellite reports through {@link com.fireflytech.core.api.satellite.Satellite#info}.
 *
 * <p>The port has no generic look-overlay framework yet, so this is a machine-local HUD handler in
 * the same style as {@link PortOverlayRenderer}.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT)
public final class SatLinkOverlayRenderer {

    private static final int TITLE_COLOR = 0xFFFF55;
    private static final int TEXT_COLOR = 0xFFFFFF;

    private SatLinkOverlayRenderer() {}

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockEntity be = level.getBlockEntity(hit.getBlockPos());
        if (!(be instanceof MachineBlockEntity machine)
            || !(machine.behavior() instanceof SatLinkBehavior link)) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = mc.getWindow().getGuiScaledWidth() / 2 + 12;
        int y = mc.getWindow().getGuiScaledHeight() / 2 + 12;
        int lineHeight = mc.font.lineHeight + 1;

        graphics.drawString(mc.font,
            Component.translatable("block.hbm1201machine.machine_satlink"), x, y,
            TITLE_COLOR, true);
        y += lineHeight;
        graphics.drawString(mc.font,
            Component.translatable("tile.machine_satlink.freq").append(": " + link.freq()),
            x, y, TEXT_COLOR, true);
        y += lineHeight;
        Component connected = Component.translatable("tile.machine_satlink.connected").append(": ")
            .append(Component.translatable(
                link.connected() ? "tile.machine_satlink.yes" : "tile.machine_satlink.no")
                .withStyle(link.connected() ? ChatFormatting.GREEN : ChatFormatting.RED));
        graphics.drawString(mc.font, connected, x, y, TEXT_COLOR, true);
        y += lineHeight;
        for (Component info : link.info()) {
            graphics.drawString(mc.font, info, x, y, TEXT_COLOR, true);
            y += lineHeight;
        }
    }
}
