package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretSentryBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Sentry turret GUI: the shared nine-slot ammo grid, FE gauge and four target toggles. */
public class TurretSentryMenu extends AbstractTurretMenu {

    public TurretSentryMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretSentryBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretSentryMenu(int windowId, Inventory inventory, TurretSentryBlockEntity be) {
        super(ModMenus.TURRET_SENTRY.get(), windowId, inventory, be);
    }

    @Override
    public TurretSentryBlockEntity blockEntity() {
        return (TurretSentryBlockEntity) this.turret;
    }
}
