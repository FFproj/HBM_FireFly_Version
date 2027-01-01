package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.TurretHimarsBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** HIMARS turret GUI: the shared turret panel with rocket pods. */
public class TurretHimarsMenu extends AbstractTurretMenu {

    public TurretHimarsMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretHimarsBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretHimarsMenu(int windowId, Inventory inventory, TurretHimarsBlockEntity be) {
        super(ModMenus.TURRET_HIMARS.get(), windowId, inventory, be);
    }

    @Override
    public TurretHimarsBlockEntity blockEntity() {
        return (TurretHimarsBlockEntity) this.turret;
    }

    /** Old HIMARS GUI: overlay row 0 when manual. */
    @Override
    public int modeOverlayRow() {
        return blockEntity().mode() == TurretHimarsBlockEntity.MODE_MANUAL ? 0 : -1;
    }

    /** Loaded pod type and remaining rockets, drawn at the top-left of the panel. */
    @Override
    public java.util.List<net.minecraft.network.chat.Component> extraStatus() {
        TurretHimarsBlockEntity be = blockEntity();
        if (be.typeLoaded < 0 || be.ammo <= 0) {
            return java.util.List.of(net.minecraft.network.chat.Component.translatable(
                "tooltip.hbm1201machine.turret_himars.empty_pod"));
        }
        return java.util.List.of(net.minecraft.network.chat.Component.translatable(
                "tooltip.hbm1201machine.turret_himars.pod." + be.typeLoaded)
            .append(" ×" + be.ammo));
    }
}
