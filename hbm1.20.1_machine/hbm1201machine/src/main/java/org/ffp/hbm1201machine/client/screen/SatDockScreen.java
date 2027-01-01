package org.ffp.hbm1201machine.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.SatDockMenu;

/** Cargo landing pad, old {@code gui_dock.png} (176x168): 15 cargo slots + chip slot. */
public class SatDockScreen extends BaseScreen<SatDockMenu> {

    public SatDockScreen(SatDockMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.SAT_DOCK;
    }
}
