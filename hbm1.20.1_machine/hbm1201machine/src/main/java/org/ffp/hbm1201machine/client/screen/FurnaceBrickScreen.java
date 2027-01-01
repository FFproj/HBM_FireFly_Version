package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceBrickBehavior;
import org.ffp.hbm1201machine.common.menu.FurnaceBrickMenu;

/** Brick furnace, old {@code gui_furnace_brick.png} panel (176x166). */
public class FurnaceBrickScreen extends BaseScreen<FurnaceBrickMenu> {

    public FurnaceBrickScreen(FurnaceBrickMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.FURNACE_BRICK;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.burnTime() > 0) {
            int burn = Math.min(13, menu.burnTime() * 13 / menu.maxBurnTime());
            if (burn > 0) {
                blit(graphics, background, leftPos + 62, topPos + 66 - burn,
                    176, 13 - burn, 14, burn);
            }
        }
        int progress = Math.min(24, menu.progress() * 24 / FurnaceBrickBehavior.PROCESS_TIME);
        if (progress > 0) {
            blit(graphics, background, leftPos + 85, topPos + 34, 176, 14, progress, 16);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(85, 34, 24, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Progress: " + menu.progress() + " / " + FurnaceBrickBehavior.PROCESS_TIME));
        }
        if (isHovering(62, 54, 14, 13, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.furnace_brick.burn", menu.burnTime(), menu.maxBurnTime()));
        }
    }
}
