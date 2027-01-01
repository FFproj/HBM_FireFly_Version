package org.ffp.hbmaddontemplate.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbmaddontemplate.DemoMachineMenu;

/**
 * Reference custom screen for {@link DemoMachineMenu}. The kit registers the screen from the
 * addon's client setup via {@code MenuScreens.register(handle.customMenuType(...), ...)}; core
 * never references this class.
 */
public final class DemoMachineScreen extends BaseScreen<DemoMachineMenu> {

    public DemoMachineScreen(DemoMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.literal("Custom menu (kit escape hatch)"),
            8, 20, 0x707070, false);
    }
}
