package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.DifurnaceBehavior;
import org.ffp.hbm1201machine.common.menu.DifurnaceMenu;

/** Blast furnace, old {@code GUIDiFurnace.png} panel (176x166). */
public class DifurnaceScreen extends BaseScreen<DifurnaceMenu> {

    private static final int FUEL_X = 44;
    private static final int FUEL_Y = 18;
    private static final int FUEL_H = 52;
    private static final int PROGRESS_X = 101;
    private static final int PROGRESS_Y = 35;

    public DifurnaceScreen(DifurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.DIFURNACE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.fuel() > 0) {
            int fill = Math.min(FUEL_H, menu.fuel() * FUEL_H / DifurnaceBehavior.MAX_FUEL);
            if (fill > 0) {
                blit(graphics, background, leftPos + FUEL_X, topPos + FUEL_Y + FUEL_H - fill,
                    201, FUEL_H - fill, 16, fill);
            }
        }

        int progress = Math.min(24, menu.progress() * 24 / DifurnaceBehavior.PROCESS_TIME);
        if (progress > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y, 176, 14,
                progress, 17);
        }

        if (menu.isProcessing()) {
            blit(graphics, background, leftPos + 63, topPos + 37, 176, 0, 14, 14);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(FUEL_X, FUEL_Y, 16, FUEL_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Fuel: " + menu.fuel() + " / " + DifurnaceBehavior.MAX_FUEL + " TU"));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, 24, 17, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Progress: " + menu.progress() + " / " + DifurnaceBehavior.PROCESS_TIME));
        }
    }
}
