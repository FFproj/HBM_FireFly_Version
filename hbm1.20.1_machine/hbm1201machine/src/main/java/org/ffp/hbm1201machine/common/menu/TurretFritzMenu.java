package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import org.ffp.hbm1201machine.common.blockentity.TurretFritzBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

/** Fritz turret GUI: shared turret panel plus the diesel tank gauge at (134,63,7x52). */
public class TurretFritzMenu extends AbstractTurretMenu {

    public TurretFritzMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (TurretFritzBlockEntity) inventory.player.level().getBlockEntity(
                buf.readBlockPos()));
    }

    public TurretFritzMenu(int windowId, Inventory inventory, TurretFritzBlockEntity be) {
        super(ModMenus.TURRET_FRITZ.get(), windowId, inventory, be);
    }

    @Override
    public TurretFritzBlockEntity blockEntity() {
        return (TurretFritzBlockEntity) this.turret;
    }

    public FluidStack fluidStack() {
        return blockEntity().tank.getFluid();
    }

    public Fluid fluid() {
        return blockEntity().tank.getFluid().getFluid();
    }

    public int fluidAmount() {
        return blockEntity().tank.getFluidAmount();
    }

    public int fluidCapacity() {
        return blockEntity().tank.getCapacity();
    }
}
