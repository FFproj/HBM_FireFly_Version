package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretMaxwellBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Maxwell turret GUI: the shared panel; ammo slots hold machine upgrades. */
public class TurretMaxwellMenu extends AbstractTurretMenu {

    public TurretMaxwellMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretMaxwellBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretMaxwellMenu(int windowId, Inventory inventory, TurretMaxwellBlockEntity be) {
        super(ModMenus.TURRET_MAXWELL.get(), windowId, inventory, be);
    }

    @Override
    public TurretMaxwellBlockEntity blockEntity() {
        return (TurretMaxwellBlockEntity) this.turret;
    }
}
