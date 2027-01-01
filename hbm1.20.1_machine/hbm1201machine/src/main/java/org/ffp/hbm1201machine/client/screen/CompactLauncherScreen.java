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
import org.ffp.hbm1201machine.common.blockentity.CompactLauncherBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.menu.CompactLauncherMenu;

/**
 * Old {@code GUIMachineCompactLauncher}: the launch-table 176x222 panel without the pad-size
 * buttons. Tanks occupy the old 36..70 region (the port launch table's 70..104 is a separate
 * pre-existing mismatch), solid 36..88, lamps at y=23, preview at (88,115).
 */
public class CompactLauncherScreen extends BaseScreen<CompactLauncherMenu> {

    private static final int TANK_X = 116;
    private static final int TANK_Y = 36;
    private static final int TANK_W = 16;
    private static final int TANK_H = 34;
    private static final int ENERGY_X = 134;
    private static final int ENERGY_Y = 113;
    private static final int ENERGY_W = 34;
    private static final int ENERGY_H = 6;
    private static final int SOLID_X = 152;
    private static final int SOLID_Y = 36;
    private static final int SOLID_W = 16;
    private static final int SOLID_H = 52;

    public CompactLauncherScreen(CompactLauncherMenu menu, Inventory inventory,
                                 Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = MachineGuiTextures.COMPACT_LAUNCHER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.fuelFluid(), menu.fuelAmount(), CompactLauncherBlockEntity.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + 134, topPos + TANK_Y, TANK_W, TANK_H,
            menu.oxidizerFluid(), menu.oxidizerAmount(),
            CompactLauncherBlockEntity.TANK_CAPACITY);

        drawSheetGauge(graphics, background, leftPos + SOLID_X, topPos + SOLID_Y,
            SOLID_W, SOLID_H, 176, 44, 16, SOLID_H,
            menu.solid(), CompactLauncherBlockEntity.MAX_SOLID);

        int energyWidth = (int) Math.round((double) ENERGY_W * menu.energy()
            / LaunchTableBlockEntity.MAX_POWER);
        if (energyWidth > 0) {
            blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
                176, 96, energyWidth, ENERGY_H);
        }

        drawReady(graphics, 121, 23, menu.liquidReady());
        drawReady(graphics, 139, 23, menu.oxidizerReady());
        drawReady(graphics, 157, 23, menu.solidReady());

        if (menu.missileValid()) {
            blit(graphics, background, leftPos + 25, topPos + 35, 176, 26, 18, 18);
        }
        if (menu.designatorReady()) {
            blit(graphics, background, leftPos + 25, topPos + 71, 176, 26, 18, 18);
        }

        // Old drawInfoPanel(guiLeft-16, guiTop+36, 16,16, 2) and type 11 at +52.
        drawInfoIcon(graphics, INFO_BLUE_LARGE, leftPos - 16, topPos + 36);
        drawInfoIcon(graphics, STAR_GREY_LARGE, leftPos - 16, topPos + 52);

        renderMissilePreview(graphics);
    }

    private void renderMissilePreview(GuiGraphics graphics) {
        ItemStack missile = menu.stack(LaunchTableBlockEntity.SLOT_MISSILE);
        if (missile.isEmpty()) return;
        float height = MissilePreviewRenderer.height(missile);
        if (height <= 0.0F) return;

        double scale = 5.0D * 18.0D / Math.max(height, 6.0F);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(leftPos + 88, topPos + 115, 100.0D);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        pose.translate(height / 2.0D * scale, 0.0D, 0.0D);
        pose.scale((float) scale, (float) scale, (float) scale);
        pose.scale(-1.0F, -1.0F, -1.0F);

        RenderSystem.enableDepthTest();
        MissilePreviewRenderer.render(missile, pose, graphics.bufferSource(),
            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        graphics.flush();
        RenderSystem.disableDepthTest();
        pose.popPose();
    }

    private void drawReady(GuiGraphics graphics, int x, int y, int state) {
        if (state == 1) {
            blit(graphics, background, leftPos + x, topPos + y, 176, 0, 6, 8);
        } else if (state == 0) {
            blit(graphics, background, leftPos + x, topPos + y, 182, 0, 6, 8);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean hasMissile = !menu.stack(LaunchTableBlockEntity.SLOT_MISSILE).isEmpty();
        if (isHovering(116, 72, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                LaunchSlotTooltips.forSlot(menu.fuelFluid(), menu.liquidFueled(),
                    hasMissile, false).toArray(Component[]::new));
        }
        if (isHovering(134, 72, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                LaunchSlotTooltips.forSlot(menu.oxidizerFluid(), menu.liquidFueled(),
                    hasMissile, true).toArray(Component[]::new));
        }
        if (isHovering(26, 36, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.missile_slot"),
                Component.translatable("tooltip.hbm1201machine.launch.missile_slot.hint"));
        }
        if (isHovering(26, 72, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.designator"),
                Component.translatable("tooltip.hbm1201machine.launch.designator.hint"));
        }
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.fuel",
                    menu.fuelAmount(), CompactLauncherBlockEntity.TANK_CAPACITY),
                LaunchSlotTooltips.typeLine(menu.fuelFluid()));
        }
        if (isHovering(134, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.oxidizer",
                    menu.oxidizerAmount(), CompactLauncherBlockEntity.TANK_CAPACITY),
                LaunchSlotTooltips.typeLine(menu.oxidizerFluid()));
        }
        if (isHovering(SOLID_X, SOLID_Y, SOLID_W, SOLID_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.solid",
                    menu.solid(), CompactLauncherBlockEntity.MAX_SOLID));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.launch.energy",
                    menu.energy(), LaunchTableBlockEntity.MAX_POWER,
                    LaunchTableBlockEntity.POWER_REQUIRED));
        }
        if (isHovering(-16, 36, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.compact_launcher.missile"));
        }
        if (isHovering(-16, 52, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("tooltip.hbm1201machine.compact_launcher.detonator"));
        }
    }
}
