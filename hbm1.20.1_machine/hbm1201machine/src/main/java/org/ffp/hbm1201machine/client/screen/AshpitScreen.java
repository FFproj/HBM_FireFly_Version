package org.ffp.hbm1201machine.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.AshpitMenu;

/** Ashpit, old {@code gui_ashpit.png} (176x168): five take-only ash slots. */
public class AshpitScreen extends BaseScreen<AshpitMenu> {

    public AshpitScreen(AshpitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.ASHPIT;
    }
}
