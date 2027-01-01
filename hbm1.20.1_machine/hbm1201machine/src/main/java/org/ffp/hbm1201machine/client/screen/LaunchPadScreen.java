package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.client.render.MissilePreviewRenderer;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity;
import org.ffp.hbm1201machine.common.menu.LaunchPadMenu;

/**
 * Old {@code GUILaunchPadLarge} (176x236): shared by the small silo pad and the large erector.
 * Seven slots, energy/twin-tank gauges, readiness lamps and the status line; no launch button.
 */
public class LaunchPadScreen extends BaseScreen<LaunchPadMenu> {

    private static final int ENERGY_X = 107;
    private static final int ENERGY_Y = 36;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;
    private static final int TANK_Y = 36;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    public LaunchPadScreen(LaunchPadMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 236;
        this.background = MachineGuiTextures.LAUNCH_PAD;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 176, 0, 16, 52,
            menu.energy(), LaunchPadBlockEntity.MAX_POWER);
        drawFluidGauge(graphics, leftPos + 125, topPos + TANK_Y, TANK_W, TANK_H,
            menu.fuelFluid(), menu.fuelAmount(), LaunchPadBlockEntity.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + 143, topPos + TANK_Y, TANK_W, TANK_H,
            menu.oxidizerFluid(), menu.oxidizerAmount(), LaunchPadBlockEntity.TANK_CAPACITY);

        drawLamp(graphics, 112, menu.missileValid());
        drawLamp(graphics, 130, menu.fuelReady() == 1);
        drawLamp(graphics, 148, menu.oxidizerReady() == 1);

        // Draw the 3D preview first: it flushes at z=100 and would depth-cover the status text.
        renderMissilePreview(graphics);
        renderStatus(graphics, menu.state());
    }

    private void drawLamp(GuiGraphics graphics, int x, boolean green) {
        blit(graphics, background, leftPos + x, topPos + 23, green ? 192 : 198, 0, 6, 8);
    }

    private void renderStatus(GuiGraphics graphics, int state) {
        String key;
        int color;
        float scale;
        if (state == LaunchPadBlockEntity.STATE_READY) {
            key = "gui.hbm1201machine.launch_pad.ready";
            color = 0xFF00FF00;
            scale = 0.8F;
        } else if (state == LaunchPadBlockEntity.STATE_LOADING) {
            key = "gui.hbm1201machine.launch_pad.loading";
            color = 0xFFFF8800;
            scale = 0.6F;
        } else {
            key = "gui.hbm1201machine.launch_pad.missing";
            color = 0xFFFF0000;
            scale = 0.5F;
        }
        // Old GUILaunchPadLarge drew the status centred at (34,107) with a per-state scale.
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(leftPos + 34, topPos + 107, 200.0D);
        pose.scale(scale, scale, 1.0F);
        Component text = Component.translatable(key);
        graphics.drawString(font, text, -font.width(text) / 2,
            -font.lineHeight / 2, color, false);
        pose.popPose();
    }

    private void renderMissilePreview(GuiGraphics graphics) {
        ItemStack missile = menu.stack(LaunchPadBlockEntity.PAD_SLOT_MISSILE);
        if (missile.isEmpty()) return;
        if (MissilePreviewRenderer.height(missile) <= 0.0F) return;
        double scale = previewScale(missile);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(leftPos + 70, topPos + 120, 100.0D);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        pose.scale((float) scale, (float) scale, (float) scale);
        pose.scale(-8.0F, -8.0F, -8.0F);
        RenderSystem.enableDepthTest();
        MissilePreviewRenderer.render(missile, pose, graphics.bufferSource(),
            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        graphics.flush();
        RenderSystem.disableDepthTest();
        pose.popPose();
    }

    /** Old per-form-factor GUI scale, with the stealth skin a bit smaller. */
    private static double previewScale(ItemStack stack) {
        if (!(stack.getItem() instanceof org.ffp.hbm1201machine.common.item.ItemMissile missile)) {
            return 1.0D;
        }
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM
            .getKey(missile).getPath();
        if (path.contains("stealth")) return 1.125D;
        return switch (missile.formFactor) {
            case ABM -> 1.45D;
            case MICRO -> 2.5D;
            case V2 -> 1.75D;
            case STRONG -> 1.375D;
            case HUGE -> 0.925D;
            case ATLAS -> 0.875D;
            case OTHER -> 1.0D;
        };
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean hasMissile = !menu.stack(LaunchPadBlockEntity.PAD_SLOT_MISSILE).isEmpty();
        if (isHovering(125, 90, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                LaunchSlotTooltips.forSlot(menu.fuelFluid(), menu.liquidFueled(),
                    hasMissile, false).toArray(Component[]::new));
        }
        if (isHovering(143, 90, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                LaunchSlotTooltips.forSlot(menu.oxidizerFluid(), menu.liquidFueled(),
                    hasMissile, true).toArray(Component[]::new));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.energy",
                    menu.energy(), LaunchPadBlockEntity.MAX_POWER,
                    LaunchPadBlockEntity.POWER_REQUIRED));
        }
        if (isHovering(125, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.fuel",
                    menu.fuelAmount(), LaunchPadBlockEntity.TANK_CAPACITY),
                LaunchSlotTooltips.typeLine(menu.fuelFluid()));
        }
        if (isHovering(143, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.oxidizer",
                    menu.oxidizerAmount(), LaunchPadBlockEntity.TANK_CAPACITY),
                LaunchSlotTooltips.typeLine(menu.oxidizerFluid()));
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 4, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
