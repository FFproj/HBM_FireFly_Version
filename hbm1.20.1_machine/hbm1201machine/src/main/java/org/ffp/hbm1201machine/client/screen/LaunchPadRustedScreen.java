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
import org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.menu.LaunchPadRustedMenu;
import org.ffp.hbm1201machine.common.missile.MissileItems;

import java.util.Random;

/**
 * Old {@code GUILaunchPadRusted}: 176x236 sheet, code/key lamps at (121/139,32), the eight-digit
 * launch code row at (109..157,85), the release button at (26,36) and the damaged-missile preview
 * at (70,120). The code is a position-seeded number, exactly like the old GUI.
 */
public class LaunchPadRustedScreen extends BaseScreen<LaunchPadRustedMenu> {

    private static final int RELEASE_X = 26;
    private static final int RELEASE_Y = 36;
    private static final int RELEASE_SIZE = 16;

    private static final int CODE_X = 109;
    private static final int CODE_Y = 85;

    public LaunchPadRustedScreen(LaunchPadRustedMenu menu, Inventory inventory,
                                 Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 236;
        this.background = MachineGuiTextures.LAUNCH_PAD_RUSTED;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        boolean hasCode = menu.stack(LaunchPadRustedBlockEntity.SLOT_CODE)
            .is(ModItems.LAUNCH_CODE.get());
        boolean hasKey = menu.stack(LaunchPadRustedBlockEntity.SLOT_KEY)
            .is(ModItems.LAUNCH_KEY.get());
        if (hasCode) blit(graphics, background, leftPos + 121, topPos + 32, 192, 0, 6, 8);
        if (hasKey) blit(graphics, background, leftPos + 139, topPos + 32, 192, 0, 6, 8);

        if (hasCode && hasKey && menu.missileLoaded()) {
            Random random = new Random(menu.position().getX() * 131_071L
                + menu.position().getZ());
            int launchCode = random.nextInt(100_000_000);
            for (int i = 0; i < 8; i++) {
                int magnitude = (int) Math.pow(10, i);
                int digit = (launchCode % (magnitude * 10)) / magnitude;
                blit(graphics, background, leftPos + CODE_X + 6 * i, topPos + CODE_Y,
                    192 + 6 * digit, 8, 6, 8);
            }
        }

        renderMissilePreview(graphics);
    }

    private void renderMissilePreview(GuiGraphics graphics) {
        if (!menu.missileLoaded()) return;
        ItemStack missile = new ItemStack(MissileItems.MISSILE_DOOMSDAY_RUSTED.get());
        if (MissilePreviewRenderer.height(missile) <= 0.0F) return;
        double scale = 0.875D;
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && insideBox((int) mouseX, (int) mouseY, RELEASE_X, RELEASE_Y,
            RELEASE_SIZE)) {
            playButtonClick();
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    LaunchPadRustedMenu.BUTTON_RELEASE);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (insideBox(mouseX, mouseY, RELEASE_X, RELEASE_Y, RELEASE_SIZE)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.launch_pad_rusted.release"),
                Component.translatable("gui.hbm1201machine.launch_pad_rusted.release1"),
                Component.translatable("gui.hbm1201machine.launch_pad_rusted.release2"));
        }
    }

    private boolean insideBox(int mouseX, int mouseY, int x, int y, int size) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + size
            && mouseY >= topPos + y && mouseY < topPos + y + size;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 4, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
