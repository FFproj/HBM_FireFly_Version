package org.ffp.hbm1201machine.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.TurretChekhovMenu;

/** Chekhov panel: the shared turret base sheet with the four target icons over the FE gauge. */
public class TurretChekhovScreen extends AbstractTurretScreen<TurretChekhovMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/turret_chekhov.png");

    public TurretChekhovScreen(TurretChekhovMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected ResourceLocation texture() {
        return TEXTURE;
    }
}
