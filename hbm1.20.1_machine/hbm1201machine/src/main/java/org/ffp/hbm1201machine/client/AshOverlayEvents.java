package org.ffp.hbm1201machine.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * 1090/1093: old {@code BlockAshes} client ash haze. Standing near {@code ash_digamma} builds a
 * 0..256 counter that decays by 2 every client tick; the screen is then covered by the scrolling
 * ash overlay. The old accumulation caps are 25% with {@code ashglasses}, 75% with SAND/LIGHT
 * protection and 95% without; 1093 resolves the SAND/LIGHT cap through the port's real
 * {@code ProtectionRegistry} helmet/filter rules (gas masks, goggles, hazmat suits).
 *
 * <p>Old {@code randomDisplayTick} rolled once per nearby random block tick (1-in-25). The port
 * scans an 8-block radius every 5 ticks and rolls the same 1-in-25 chance when ash is present;
 * the overlay itself is a single stretched scrolling blit rather than the old two rotated quads.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AshOverlayEvents {

    private static final ResourceLocation ASH_TEXTURE =
        new ResourceLocation("hbm1201resource", "textures/misc/overlay_ash.png");
    private static final ResourceLocation ASH_BLOCK =
        new ResourceLocation("hbm1201resource", "ash_digamma");
    private static final RandomSource RANDOM = RandomSource.create();

    private static int ashes;

    private AshOverlayEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ashes = 0;
            return;
        }
        if (mc.isPaused()) return;

        if (ashes > 0) ashes = Math.max(0, ashes - 2);

        if (mc.level.getGameTime() % 5L != 0L) return;
        BlockPos center = mc.player.blockPosition();
        boolean nearby = false;
        for (int dx = -8; dx <= 8 && !nearby; dx += 2) {
            for (int dz = -8; dz <= 8 && !nearby; dz += 2) {
                for (int dy = -3; dy <= 4 && !nearby; dy += 2) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (mc.level.getBlockState(pos).is(
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ASH_BLOCK))) {
                        nearby = true;
                    }
                }
            }
        }
        if (!nearby) return;
        int cap = capFor(mc.player);
        if (ashes < cap && RANDOM.nextInt(25) == 0) ashes++;
    }

    private static int capFor(Player player) {
        ItemStack helmet = player.getInventory().getArmor(3);
        if (helmet.isEmpty()) return 243;
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(helmet.getItem());
        if (id != null && id.getPath().contains("ashglasses")) return 64;
        if (com.fireflytech.core.api.hazard.ProtectionRegistry.hasAnyProtection(
            player, com.fireflytech.core.api.hazard.ProtectionClass.SAND,
            com.fireflytech.core.api.hazard.ProtectionClass.LIGHT)) {
            return 192;
        }
        return 243;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || ashes <= 0) return;

        float alpha = Math.min(0.92F, ashes / 256.0F * 0.98F);
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        float scroll = (float) ((mc.level == null ? 0L : mc.level.getGameTime()) % 64L) / 64.0F;
        GuiGraphics graphics = event.getGuiGraphics();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        graphics.blit(ASH_TEXTURE, 0, 0, width, height, 0.0F, scroll, 64, 64, 64, 64);
        graphics.blit(ASH_TEXTURE, 0, 0, width, height, 0.35F, scroll * 0.6F, 64, 64, 64, 64);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
