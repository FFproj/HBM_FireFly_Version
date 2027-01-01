package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.WasteDrumMenu;

/** Old {@code GUIWasteDrum} (176x189): static 12-slot cask panel. */
public class WasteDrumScreen extends BaseScreen<WasteDrumMenu> {

    public WasteDrumScreen(WasteDrumMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 189;
        this.background = MachineGuiTextures.WASTE_DRUM;
    }
}
