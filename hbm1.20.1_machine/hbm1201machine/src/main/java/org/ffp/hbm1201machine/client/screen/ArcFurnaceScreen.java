package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.ArcFurnaceMenu;

/** Solid-mode arc furnace, old {@code gui_arc_furnace.png} panel. */
public class ArcFurnaceScreen extends BaseScreen<ArcFurnaceMenu> {

    public ArcFurnaceScreen(ArcFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.background = MachineGuiTextures.ARC_FURNACE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long max = Math.max(1, menu.maxEnergy());
        int power = (int) (menu.energy() * 70 / max);
        if (power > 0) blit(graphics, background, leftPos + 8, topPos + 106 - power, 176, 70 - power, 7, power);

        int progress = menu.progress() * 70 / menu.duration();
        if (progress > 0) blit(graphics, background, leftPos + 17, topPos + 106 - progress, 183, 70 - progress, 7, progress);

        if (menu.isRunning()) blit(graphics, background, leftPos + 7, topPos + 17, 190, 0, 18, 18);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(8, 36, 7, 70, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(menu.maxEnergy())));
        }
        if (isHovering(17, 36, 7, 70, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.progress() * 100 / menu.duration() + "%"));
        }
    }
}
