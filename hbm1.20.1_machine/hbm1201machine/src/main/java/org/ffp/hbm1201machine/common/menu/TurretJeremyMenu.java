package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretJeremyBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Jeremy turret GUI: the shared turret panel with 240mm shells. */
public class TurretJeremyMenu extends AbstractTurretMenu {

    public TurretJeremyMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretJeremyBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretJeremyMenu(int windowId, Inventory inventory, TurretJeremyBlockEntity be) {
        super(ModMenus.TURRET_JEREMY.get(), windowId, inventory, be);
    }

    @Override
    public TurretJeremyBlockEntity blockEntity() {
        return (TurretJeremyBlockEntity) this.turret;
    }
}
