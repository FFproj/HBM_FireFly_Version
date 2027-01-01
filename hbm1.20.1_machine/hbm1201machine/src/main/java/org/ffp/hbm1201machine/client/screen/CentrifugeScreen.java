package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior;
import org.ffp.hbm1201machine.common.menu.CentrifugeMenu;

/** Centrifuge, old {@code gui_centrifuge.png} (176x190 panel, player slots at y=107). */
public class CentrifugeScreen extends BaseScreen<CentrifugeMenu> {

    private static final int INFO_X = 20;
    private static final int INFO_Y = 84;

    public CentrifugeScreen(CentrifugeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = MachineGuiTextures.CENTRIFUGE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Old GUIMachineCentrifuge: energy bar (9,13,16x35, sprite at u=176,v=0) and four
        // 12x36 progress bars above the output slots (sprite at u=176, v=35..71).
        drawSheetGauge(graphics, background, leftPos + 9, topPos + 13, 16, 35,
            176, 0, 16, 35, menu.energy(), menu.maxEnergy());
        int scaled = menu.progress() * 145 / CentrifugeBehavior.PROCESS_TIME;
        for (int i = 0; i < CentrifugeBehavior.OUTPUT_COUNT && scaled > 0; i++) {
            int part = Math.min(scaled, 36);
            graphics.blit(background, leftPos + 65 + i * 20, topPos + 50 - part,
                12, part, 176, 71 - part, 12, part, 256, 256);
            scaled -= part;
        }
        graphics.drawString(font, Component.translatable(menu.isRunning()
                ? "gui.hbm1201machine.centrifuge.spinning"
                : "gui.hbm1201machine.centrifuge.idle"), leftPos + INFO_X,
            topPos + INFO_Y, menu.isRunning() ? 0x308030 : 0x606060, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(9, 13, 16, 35, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy", menu.energy(), menu.maxEnergy() + " FE"));
        }
    }
}
