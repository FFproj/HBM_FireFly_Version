package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretArtyBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Arty turret GUI: the shared panel with artillery shells. */
public class TurretArtyMenu extends AbstractTurretMenu {

    public TurretArtyMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretArtyBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretArtyMenu(int windowId, Inventory inventory, TurretArtyBlockEntity be) {
        super(ModMenus.TURRET_ARTY.get(), windowId, inventory, be);
    }

    @Override
    public TurretArtyBlockEntity blockEntity() {
        return (TurretArtyBlockEntity) this.turret;
    }

    /** Old Arty GUI: overlay row 0 for cannon, row 18 for manual. */
    @Override
    public int modeOverlayRow() {
        return switch (blockEntity().mode()) {
            case TurretArtyBlockEntity.MODE_CANNON -> 0;
            case TurretArtyBlockEntity.MODE_MANUAL -> 18;
            default -> -1;
        };
    }
}
