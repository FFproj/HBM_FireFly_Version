package org.ffp.hbm1201machine.client.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.TurretSentryMenu;

/** Sentry panel using the old {@code gui_turret_sentry.png} sheet. */
public class TurretSentryScreen extends AbstractTurretScreen<TurretSentryMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/weapon/gui_turret_sentry.png");

    public TurretSentryScreen(TurretSentryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected ResourceLocation texture() {
        return TEXTURE;
    }
}
