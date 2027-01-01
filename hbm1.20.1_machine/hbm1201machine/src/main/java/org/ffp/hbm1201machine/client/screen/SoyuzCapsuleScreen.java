package org.ffp.hbm1201machine.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.SoyuzCapsuleMenu;

/** Soyuz capsule, old {@code gui_soyuz_capsule.png} (176x168): 18 cargo slots + module slot. */
public class SoyuzCapsuleScreen extends BaseScreen<SoyuzCapsuleMenu> {

    public SoyuzCapsuleScreen(SoyuzCapsuleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.SOYUZ_CAPSULE;
    }
}
