package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.BreederMenu;

/** Old {@code GUIMachineReactorBreeding} (176x166). */
public class BreederScreen extends BaseScreen<BreederMenu> {

    public BreederScreen(BreederMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.BREEDER;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(78, 36, 24, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Flux: " + menu.flux() + ", Progress: " + menu.progress() + "%"));
        }
    }
}
