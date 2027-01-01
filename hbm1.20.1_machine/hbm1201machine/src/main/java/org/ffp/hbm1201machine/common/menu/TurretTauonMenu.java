package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretTauonBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Tauon turret GUI: the shared turret panel with uranium tau rounds. */
public class TurretTauonMenu extends AbstractTurretMenu {

    public TurretTauonMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretTauonBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretTauonMenu(int windowId, Inventory inventory, TurretTauonBlockEntity be) {
        super(ModMenus.TURRET_TAUON.get(), windowId, inventory, be);
    }

    @Override
    public TurretTauonBlockEntity blockEntity() {
        return (TurretTauonBlockEntity) this.turret;
    }
}
