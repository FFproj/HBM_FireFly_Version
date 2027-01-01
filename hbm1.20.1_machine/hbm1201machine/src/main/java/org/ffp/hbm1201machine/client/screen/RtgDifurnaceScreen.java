package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.RtgDifurnaceBehavior;
import org.ffp.hbm1201machine.common.menu.RtgDifurnaceMenu;

/** Old {@code GUIMachineDiFurnaceRTG} (176x166): heat icon at (58,36), progress at (101,35). */
public class RtgDifurnaceScreen extends BaseScreen<RtgDifurnaceMenu> {

    private static final int HEAT_X = 58;
    private static final int HEAT_Y = 36;
    private static final int PROGRESS_X = 101;
    private static final int PROGRESS_Y = 35;

    public RtgDifurnaceScreen(RtgDifurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.RTG_DIFURNACE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.heat() >= RtgDifurnaceBehavior.MIN_HEAT) {
            blit(graphics, background, leftPos + HEAT_X, topPos + HEAT_Y, 176, 31, 18, 16);
        }
        int progress = Math.min(24,
            menu.progress() * 24 / RtgDifurnaceBehavior.PROCESS_TIME);
        if (progress > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                176, 14, progress, 17);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(HEAT_X, HEAT_Y, 18, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.heat", menu.heat() + " TU"));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, 24, 17, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Progress: " + menu.progress() + " / " + RtgDifurnaceBehavior.PROCESS_TIME));
        }
    }
}
