package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.KeyForgeMenu;

/** Old {@code GUIMachineKeyForge} (176x186): three key slots, no bars or buttons. */
public class KeyForgeScreen extends BaseScreen<KeyForgeMenu> {

    public KeyForgeScreen(KeyForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = MachineGuiTextures.KEY_FORGE;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
