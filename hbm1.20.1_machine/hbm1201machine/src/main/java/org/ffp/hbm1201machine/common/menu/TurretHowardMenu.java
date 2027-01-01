package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretHowardBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Howard turret GUI: the shared turret panel with 30mm DGK belts. */
public class TurretHowardMenu extends AbstractTurretMenu {

    public TurretHowardMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretHowardBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretHowardMenu(int windowId, Inventory inventory, TurretHowardBlockEntity be) {
        super(ModMenus.TURRET_HOWARD.get(), windowId, inventory, be);
    }

    @Override
    public TurretHowardBlockEntity blockEntity() {
        return (TurretHowardBlockEntity) this.turret;
    }
}
