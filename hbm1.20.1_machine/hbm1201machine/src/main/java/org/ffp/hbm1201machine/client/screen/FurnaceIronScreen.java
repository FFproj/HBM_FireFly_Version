package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.FurnaceIronMenu;

/** Iron furnace, using the old {@code gui_furnace_iron.png} panel unchanged. */
public class FurnaceIronScreen extends BaseScreen<FurnaceIronMenu> {

    private static final int BAR_X = 53;
    private static final int BAR_W = 70;
    private static final int PROGRESS_Y = 36;
    private static final int BURN_Y = 45;
    private static final int FLAME_X = 70;
    private static final int FLAME_Y = 16;

    public FurnaceIronScreen(FurnaceIronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.FURNACE_IRON;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int progress = Math.min(menu.progress(), menu.processingTime());
        int progressWidth = BAR_W * progress / menu.processingTime();
        if (progressWidth > 0) {
            blit(graphics, background, leftPos + BAR_X, topPos + PROGRESS_Y, 176, 18, progressWidth, 5);
        }

        int burnWidth = BAR_W * Math.min(menu.burnTime(), menu.maxBurnTime()) / menu.maxBurnTime();
        if (burnWidth > 0) {
            blit(graphics, background, leftPos + BAR_X, topPos + BURN_Y, 176, 23, burnWidth, 5);
        }

        if (menu.isSmelting()) {
            blit(graphics, background, leftPos + FLAME_X, topPos + FLAME_Y, 176, 0, 18, 18);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(BAR_X - 1, PROGRESS_Y - 1, BAR_W + 2, 7, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.progress() * 100 / menu.processingTime() + "%"));
        }
        if (isHovering(BAR_X - 1, BURN_Y - 1, BAR_W + 2, 7, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.burnTime() / 20 + "s"));
        }
    }
}
