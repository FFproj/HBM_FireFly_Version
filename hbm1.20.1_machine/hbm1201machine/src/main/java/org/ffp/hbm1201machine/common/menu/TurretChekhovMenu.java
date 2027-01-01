package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretChekhovBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Chekhov turret GUI: the shared nine-slot ammo grid, FE gauge and four target toggles. */
public class TurretChekhovMenu extends AbstractTurretMenu {

    public TurretChekhovMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretChekhovBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretChekhovMenu(int windowId, Inventory inventory, TurretChekhovBlockEntity be) {
        super(ModMenus.TURRET_CHEKHOV.get(), windowId, inventory, be);
    }

    @Override
    public TurretChekhovBlockEntity blockEntity() {
        return (TurretChekhovBlockEntity) this.turret;
    }
}
