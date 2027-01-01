package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old first-person helmet overlay: a full-screen blur frame whose index follows the mask's damage.
 *
 * <p>Old {@code ArmorGasMask.renderHelmetOverlay}: goggles and the M65 use the goggles frames, the
 * plain gas mask uses the mask frames, everything else draws nothing.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MaskOverlayEvents {

    private static final ResourceLocation[] MASK_FRAMES = frames("overlay_gasmask");
    private static final ResourceLocation[] GOGGLES_FRAMES = frames("overlay_goggles");

    private MaskOverlayEvents() {}

    private static ResourceLocation[] frames(String prefix) {
        ResourceLocation[] frames = new ResourceLocation[6];
        for (int i = 0; i < frames.length; i++) {
            // Assets live under the nuclear namespace; the jar's mod id is hbm1201machine.
            frames[i] = new ResourceLocation(Hbm1201nuclear.MODID,
                "textures/misc/" + prefix + "_" + i + ".png");
        }
        return frames;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON) return;

        ResourceLocation texture = overlayFor(mc.player.getItemBySlot(EquipmentSlot.HEAD));
        if (texture == null) return;

        GuiGraphics graphics = event.getGuiGraphics();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        // The vignette frames are black with an alpha ramp; without blending the HUD blit writes
        // them opaque and the whole screen goes black (user report 2026-11-19: M65 black screen).
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        graphics.blit(texture, 0, 0, width, height, 0.0F, 0.0F, 256, 256, 256, 256);
    }

    private static ResourceLocation overlayFor(ItemStack helmet) {
        Item item = helmet.getItem();
        if (item == ModItems.GAS_MASK.get()) return frame(MASK_FRAMES, helmet);
        if (item == ModItems.GAS_MASK_M65.get() || item == ModItems.GOGGLES.get()) {
            return frame(GOGGLES_FRAMES, helmet);
        }
        return null;
    }

    private static ResourceLocation frame(ResourceLocation[] frames, ItemStack stack) {
        int max = stack.getMaxDamage();
        int index = max <= 0 ? 0 : (int) ((double) stack.getDamageValue() / max * 6.0D);
        return frames[Math.min(index, frames.length - 1)];
    }
}
