package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretFriendlyBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Friendly turret GUI: the shared turret panel with 5.56mm ammo. */
public class TurretFriendlyMenu extends AbstractTurretMenu {

    public TurretFriendlyMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretFriendlyBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretFriendlyMenu(int windowId, Inventory inventory, TurretFriendlyBlockEntity be) {
        super(ModMenus.TURRET_FRIENDLY.get(), windowId, inventory, be);
    }

    @Override
    public TurretFriendlyBlockEntity blockEntity() {
        return (TurretFriendlyBlockEntity) this.turret;
    }
}
