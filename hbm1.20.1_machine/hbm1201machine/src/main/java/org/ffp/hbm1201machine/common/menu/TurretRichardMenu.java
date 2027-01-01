package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretRichardBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Richard turret GUI: the shared turret panel with rocket ammo. */
public class TurretRichardMenu extends AbstractTurretMenu {

    public TurretRichardMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretRichardBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretRichardMenu(int windowId, Inventory inventory, TurretRichardBlockEntity be) {
        super(ModMenus.TURRET_RICHARD.get(), windowId, inventory, be);
    }

    @Override
    public TurretRichardBlockEntity blockEntity() {
        return (TurretRichardBlockEntity) this.turret;
    }

    public int loaded() {
        return blockEntity().loaded;
    }
}
