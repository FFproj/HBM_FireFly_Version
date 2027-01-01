package org.ffp.hbm1201machine.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.TurretRichardMenu;

/** Richard panel using the old {@code gui_turret_richard.png} sheet. */
public class TurretRichardScreen extends AbstractTurretScreen<TurretRichardMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/weapon/gui_turret_richard.png");

    public TurretRichardScreen(TurretRichardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected ResourceLocation texture() {
        return TEXTURE;
    }
}
