package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionKlystronBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 194x200 klystron GUI: FE buffer, air tank and the target-output field. */
public class FusionKlystronMenu extends BaseMenu {

    private final FusionKlystronBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle target;
    private final MenuDataBuilder.Handle output;
    private final MenuDataBuilder.Handle air;

    public FusionKlystronMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (FusionKlystronBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public FusionKlystronMenu(int windowId, Inventory inventory,
                              @Nullable FusionKlystronBlockEntity be) {
        super(ModMenus.FUSION_KLYSTRON.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(() -> be == null ? 0L : be.energyStored());
        this.target = builder.longValue(() -> be == null ? 0L : be.outputTarget());
        this.output = builder.longValue(() -> be == null ? 0L : be.output());
        this.air = builder.tank(() -> be == null ? null : be.airTank().getFluidStack(),
            () -> be == null ? 0 : be.airTank().getCapacity());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerSlots(inventory, 17, 118);
    }

    private void addPlayerSlots(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, y + 58));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        be.setOutputTarget(id);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public long energy() { return longAt(data, energy.index()); }
    public long target() { return longAt(data, target.index()); }
    public long output() { return longAt(data, output.index()); }
    public long airAmount() { return longAt(data, air.index()); }
    public long airCapacity() { return longAt(data, air.index() + 2); }
    @Nullable public Fluid airFluid() { return FluidIds.byId(data.get(air.index() + 4)); }
}
