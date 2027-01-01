package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.client.render.MissilePreviewRenderer;
import org.ffp.hbm1201machine.common.menu.MissileAssemblyMenu;

/** Old {@code GUIMachineMissileAssembly}: 176x222 panel, assemble button at (115,35). */
public class MissileAssemblyScreen extends BaseScreen<MissileAssemblyMenu> {

    private static final int BUTTON_X = 115;
    private static final int BUTTON_Y = 35;
    private static final int BUTTON_SIZE = 18;

    public MissileAssemblyScreen(MissileAssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = MachineGuiTextures.MISSILE_ASSEMBLY;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Old ready icons: chip / warhead / fuselage / fins / thruster.
        drawReady(graphics, 13, 23, menu.chipReady());
        drawReady(graphics, 31, 23, menu.warheadReady());
        drawReady(graphics, 49, 23, menu.fuselageReady());
        int fins = menu.stabilityReady();
        if (fins == 1) blit(graphics, background, leftPos + 67, topPos + 23, 194, 0, 6, 8);
        else if (fins == 0) blit(graphics, background, leftPos + 67, topPos + 23, 200, 0, 6, 8);
        drawReady(graphics, 85, 23, menu.thrusterReady());

        if (menu.canBuild()) {
            blit(graphics, background, leftPos + BUTTON_X, topPos + BUTTON_Y, 176, 0,
                BUTTON_SIZE, BUTTON_SIZE);
        }

        renderMissilePreview(graphics);
    }

    /** Old GUIMachineMissileAssembly's rotating 3D preview at (88, 98). */
    private void renderMissilePreview(GuiGraphics graphics) {
        ItemStack warhead = menu.stack(1);
        ItemStack fuselage = menu.stack(2);
        ItemStack fins = menu.stack(3);
        ItemStack thruster = menu.stack(4);
        if (warhead.isEmpty() && fuselage.isEmpty() && thruster.isEmpty()) return;

        float height = MissilePreviewRenderer.height(warhead, fuselage, thruster);
        double scale = 8.0D * 18.0D / Math.max(height, 6.0F);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(leftPos + 88, topPos + 98, 100.0D);
        pose.mulPose(Axis.YP.rotationDegrees((System.currentTimeMillis() / 10L) % 360L));
        pose.translate(height / 2.0D * scale, 0.0D, 0.0D);
        pose.scale((float) scale, (float) scale, (float) scale);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(-90.0F));
        pose.scale(-1.0F, -1.0F, -1.0F);

        RenderSystem.enableDepthTest();
        MissilePreviewRenderer.renderStacks(warhead, fuselage, fins, thruster, pose,
            graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        graphics.flush();
        RenderSystem.disableDepthTest();
        pose.popPose();
    }

    private void drawReady(GuiGraphics graphics, int x, int y, int state) {
        if (state == 1) {
            blit(graphics, background, leftPos + x, topPos + y, 194, 0, 6, 8);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && menu.canBuild()
            && isHovering(BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE, mouseX, mouseY)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                MissileAssemblyMenu.BUTTON_ASSEMBLE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
